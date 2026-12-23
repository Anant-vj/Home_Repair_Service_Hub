package edu.sst.homerepairservicehub.service;

import edu.sst.homerepairservicehub.dto.RepairRequestCreateRequest;
import edu.sst.homerepairservicehub.dto.RepairRequestPageResponse;
import edu.sst.homerepairservicehub.dto.RepairRequestPatchRequest;
import edu.sst.homerepairservicehub.dto.RepairRequestReplaceRequest;
import edu.sst.homerepairservicehub.dto.RepairRequestResponse;
import edu.sst.homerepairservicehub.entity.CustomerProfile;
import edu.sst.homerepairservicehub.entity.RepairRequest;
import edu.sst.homerepairservicehub.exception.CustomerProfileNotFoundException;
import edu.sst.homerepairservicehub.exception.InvalidRequestException;
import edu.sst.homerepairservicehub.exception.RepairRequestNotFoundException;
import edu.sst.homerepairservicehub.repository.CustomerProfileRepository;
import edu.sst.homerepairservicehub.repository.RepairRequestRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RepairRequestServiceTest {

    @Mock
    private RepairRequestRepository repairRequestRepository;

    @Mock
    private CustomerProfileRepository customerProfileRepository;

    private RepairRequestService service;

    @BeforeEach
    void setUp() {
        service = new RepairRequestService(repairRequestRepository, customerProfileRepository);
    }

    @Test
    void createPersistsListingUnderExistingOwnerAndAllowsEmptyTags() {
        CustomerProfile owner = profile(1L, "Sam Patel", "sam@example.test");
        when(customerProfileRepository.findById(1L)).thenReturn(Optional.of(owner));
        when(repairRequestRepository.saveAndFlush(any(RepairRequest.class)))
                .thenAnswer(invocation -> {
                    RepairRequest request = invocation.getArgument(0);
                    ReflectionTestUtils.setField(request, "id", 10L);
                    return request;
                });

        RepairRequestCreateRequest createRequest = new RepairRequestCreateRequest(
                "  Leaking kitchen tap  ",
                "  Kitchen tap leaks at the base  ",
                List.of("Plumbing", "plumbing", "kitchen"),
                1L
        );

        RepairRequestResponse response = service.create(createRequest);
        assertThat(response.id()).isEqualTo(10L);
        assertThat(response.title()).isEqualTo("Leaking kitchen tap");
        assertThat(response.description()).isEqualTo("Kitchen tap leaks at the base");
        assertThat(response.tags()).containsExactly("Plumbing", "kitchen");
        assertThat(response.ownerId()).isEqualTo(1L);

        RepairRequestResponse noTags = service.create(new RepairRequestCreateRequest(
                "Loose hinge",
                "Cabinet hinge needs tightening",
                List.of(),
                1L
        ));
        assertThat(noTags.tags()).isEmpty();
    }

    @Test
    void createThrowsCustomerProfileNotFoundWhenOwnerMissing() {
        when(customerProfileRepository.findById(404L)).thenReturn(Optional.empty());

        RepairRequestCreateRequest createRequest = new RepairRequestCreateRequest(
                "Leaking kitchen tap",
                "Kitchen tap leaks at the base",
                List.of("plumbing"),
                404L
        );

        assertThatThrownBy(() -> service.create(createRequest))
                .isInstanceOf(CustomerProfileNotFoundException.class);
    }

    @Test
    void findAllReturnsSortedPageResponse() {
        CustomerProfile owner = profile(1L, "Sam Patel", "sam@example.test");
        RepairRequest item = listing(10L, "Leaking kitchen tap", "Kitchen tap leaks at the base", Set.of("plumbing"), owner);
        Pageable pageable = PageRequest.of(0, 10, Sort.by(Sort.Direction.ASC, "id"));
        when(repairRequestRepository.findAll(pageable))
                .thenReturn(new PageImpl<>(List.of(item), pageable, 1));

        RepairRequestPageResponse response = service.findAll(0, 10);

        assertThat(response.content()).hasSize(1);
        assertThat(response.totalElements()).isEqualTo(1L);
        assertThat(response.totalPages()).isEqualTo(1);
        assertThat(response.first()).isTrue();
        assertThat(response.last()).isTrue();
    }

    @Test
    void findByIdThrowsNotFoundOrInvalidRequest() {
        when(repairRequestRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findById(99L))
                .isInstanceOf(RepairRequestNotFoundException.class);
        assertThatThrownBy(() -> service.findById(-1L))
                .isInstanceOf(InvalidRequestException.class);
    }

    @Test
    void replaceUpdatesEditableFieldsAndPreservesId() {
        CustomerProfile owner1 = profile(1L, "Sam Patel", "sam@example.test");
        CustomerProfile owner2 = profile(2L, "Maya Lin", "maya@example.test");
        RepairRequest existing = listing(10L, "Old title", "Old description", Set.of("plumbing"), owner1);

        when(repairRequestRepository.findById(10L)).thenReturn(Optional.of(existing));
        when(customerProfileRepository.findById(2L)).thenReturn(Optional.of(owner2));
        when(repairRequestRepository.saveAndFlush(existing)).thenReturn(existing);

        RepairRequestReplaceRequest request = new RepairRequestReplaceRequest(
                "Bathroom pipe leak",
                "Pipe drips below sink",
                List.of("plumbing", "bathroom"),
                2L
        );

        RepairRequestResponse response = service.replace(10L, request);

        assertThat(response.id()).isEqualTo(10L);
        assertThat(response.title()).isEqualTo("Bathroom pipe leak");
        assertThat(response.ownerId()).isEqualTo(2L);
        assertThat(response.tags()).containsExactly("plumbing", "bathroom");
    }

    @Test
    void patchPreservesOmittedFieldsClearsTagsAndAllowsNoOp() {
        CustomerProfile owner = profile(1L, "Sam Patel", "sam@example.test");
        RepairRequest existing = listing(
                10L,
                "Leaking kitchen tap",
                "Kitchen tap leaks at the base",
                Set.of("plumbing"),
                owner
        );

        when(repairRequestRepository.findById(10L)).thenReturn(Optional.of(existing));
        when(repairRequestRepository.saveAndFlush(existing)).thenReturn(existing);

        RepairRequestPatchRequest patchDesc = new RepairRequestPatchRequest();
        patchDesc.setDescription("Kitchen tap leaks steadily at the base");
        RepairRequestResponse updated = service.patch(10L, patchDesc);

        assertThat(updated.title()).isEqualTo("Leaking kitchen tap");
        assertThat(updated.description()).isEqualTo("Kitchen tap leaks steadily at the base");
        assertThat(updated.tags()).containsExactly("plumbing");
        assertThat(updated.ownerId()).isEqualTo(1L);

        RepairRequestPatchRequest clearTags = new RepairRequestPatchRequest();
        clearTags.setTags(List.of());
        assertThat(service.patch(10L, clearTags).tags()).isEmpty();

        RepairRequestPatchRequest noOp = new RepairRequestPatchRequest();
        assertThat(service.patch(10L, noOp).title()).isEqualTo("Leaking kitchen tap");
    }

    @Test
    void patchRejectsExplicitNullFieldsWithFieldErrors() {
        CustomerProfile owner = profile(1L, "Sam Patel", "sam@example.test");
        RepairRequest existing = listing(10L, "Leaking kitchen tap", "Kitchen tap leaks", Set.of("plumbing"), owner);
        when(repairRequestRepository.findById(10L)).thenReturn(Optional.of(existing));

        RepairRequestPatchRequest nullOwner = new RepairRequestPatchRequest();
        nullOwner.setOwnerId(null);

        assertThatThrownBy(() -> service.patch(10L, nullOwner))
                .isInstanceOf(InvalidRequestException.class)
                .satisfies(ex -> assertThat(((InvalidRequestException) ex).getFieldErrors()).containsKey("ownerId"));

        RepairRequestPatchRequest nullTags = new RepairRequestPatchRequest();
        nullTags.setTags(null);

        assertThatThrownBy(() -> service.patch(10L, nullTags))
                .isInstanceOf(InvalidRequestException.class)
                .satisfies(ex -> assertThat(((InvalidRequestException) ex).getFieldErrors()).containsKey("tags"));
    }

    @Test
    void findByOwnerIdChecksOwnerExistsBeforeQueryingAndReturnsEmptyPageFlags() {
        Pageable pageable = PageRequest.of(0, 10, Sort.by(Sort.Direction.ASC, "id"));
        when(customerProfileRepository.existsById(99L)).thenReturn(false);

        assertThatThrownBy(() -> service.findByOwnerId(99L, 0, 10))
                .isInstanceOf(CustomerProfileNotFoundException.class);
        verify(repairRequestRepository, never()).findByOwner_Id(99L, pageable);

        when(customerProfileRepository.existsById(1L)).thenReturn(true);
        when(repairRequestRepository.findByOwner_Id(1L, pageable))
                .thenReturn(new PageImpl<>(List.of(), pageable, 0));

        RepairRequestPageResponse empty = service.findByOwnerId(1L, 0, 10);
        assertThat(empty.content()).isEmpty();
        assertThat(empty.totalElements()).isEqualTo(0L);
        assertThat(empty.totalPages()).isEqualTo(0);
        assertThat(empty.first()).isTrue();
        assertThat(empty.last()).isTrue();
    }

    @Test
    void searchByTagValidatesInput() {
        assertThatThrownBy(() -> service.searchByTag(" ", 0, 10))
                .isInstanceOf(InvalidRequestException.class);
        assertThatThrownBy(() -> service.searchByTag("x".repeat(41), 0, 10))
                .isInstanceOf(InvalidRequestException.class);
    }

    private CustomerProfile profile(Long id, String name, String email) {
        CustomerProfile profile = new CustomerProfile(name, email, "North District", Set.of("north-district"));
        ReflectionTestUtils.setField(profile, "id", id);
        return profile;
    }

    private RepairRequest listing(Long id, String title, String description, Set<String> tags, CustomerProfile owner) {
        RepairRequest listing = new RepairRequest(title, description, new LinkedHashSet<>(tags), owner);
        ReflectionTestUtils.setField(listing, "id", id);
        return listing;
    }
}
