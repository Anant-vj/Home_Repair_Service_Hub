package edu.sst.homerepairservicehub.service;

import edu.sst.homerepairservicehub.dto.RepairRequestCreateRequest;
import edu.sst.homerepairservicehub.dto.RepairRequestPatchRequest;
import edu.sst.homerepairservicehub.dto.RepairRequestReplaceRequest;
import edu.sst.homerepairservicehub.dto.RepairRequestResponse;
import edu.sst.homerepairservicehub.entity.CustomerProfile;
import edu.sst.homerepairservicehub.entity.RepairRequest;
import edu.sst.homerepairservicehub.repository.CustomerProfileRepository;
import edu.sst.homerepairservicehub.repository.RepairRequestRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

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
    void createPersistsListingUnderExistingOwner() {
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
    }

    @Test
    void createThrowsNotFoundWhenOwnerMissing() {
        when(customerProfileRepository.findById(404L)).thenReturn(Optional.empty());

        RepairRequestCreateRequest createRequest = new RepairRequestCreateRequest(
                "Leaking kitchen tap",
                "Kitchen tap leaks at the base",
                List.of("plumbing"),
                404L
        );

        assertThatThrownBy(() -> service.create(createRequest))
                .isInstanceOf(ResponseStatusException.class)
                .extracting(ex -> ((ResponseStatusException) ex).getStatusCode())
                .isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void replaceUpdatesEditableFieldsAndPreservesId() {
        CustomerProfile owner1 = profile(1L, "Sam Patel", "sam@example.test");
        CustomerProfile owner2 = profile(2L, "Maya Lin", "maya@example.test");
        RepairRequest existing = listing(10L, "Old title", "Old desc", Set.of("plumbing"), owner1);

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
    void patchSingleFieldPreservesOtherFields() {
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

        RepairRequestPatchRequest patch = new RepairRequestPatchRequest();
        patch.setDescription("Kitchen tap leaks steadily at the base");

        RepairRequestResponse response = service.patch(10L, patch);

        assertThat(response.id()).isEqualTo(10L);
        assertThat(response.title()).isEqualTo("Leaking kitchen tap");
        assertThat(response.description()).isEqualTo("Kitchen tap leaks steadily at the base");
        assertThat(response.tags()).containsExactly("plumbing");
        assertThat(response.ownerId()).isEqualTo(1L);
    }

    @Test
    void patchRejectsExplicitNullOwnerIdWithBadRequest() {
        CustomerProfile owner = profile(1L, "Sam Patel", "sam@example.test");
        RepairRequest existing = listing(10L, "Leaking kitchen tap", "Desc", Set.of("plumbing"), owner);
        when(repairRequestRepository.findById(10L)).thenReturn(Optional.of(existing));

        RepairRequestPatchRequest patch = new RepairRequestPatchRequest();
        patch.setOwnerId(null);

        assertThatThrownBy(() -> service.patch(10L, patch))
                .isInstanceOf(ResponseStatusException.class)
                .extracting(ex -> ((ResponseStatusException) ex).getStatusCode())
                .isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void findByOwnerIdChecksOwnerExistsBeforeQueryingListings() {
        when(customerProfileRepository.existsById(99L)).thenReturn(false);

        assertThatThrownBy(() -> service.findByOwnerId(99L))
                .isInstanceOf(ResponseStatusException.class)
                .extracting(ex -> ((ResponseStatusException) ex).getStatusCode())
                .isEqualTo(HttpStatus.NOT_FOUND);
        verify(repairRequestRepository, never()).findByOwner_Id(99L);

        when(customerProfileRepository.existsById(1L)).thenReturn(true);
        when(repairRequestRepository.findByOwner_Id(1L)).thenReturn(List.of());
        assertThat(service.findByOwnerId(1L)).isEmpty();
    }

    @Test
    void searchByTagRejectsBlankInput() {
        assertThatThrownBy(() -> service.searchByTag(" "))
                .isInstanceOf(ResponseStatusException.class)
                .extracting(ex -> ((ResponseStatusException) ex).getStatusCode())
                .isEqualTo(HttpStatus.BAD_REQUEST);
    }

    private CustomerProfile profile(Long id, String name, String email) {
        CustomerProfile profile = new CustomerProfile(name, email, "North", Set.of("north-district"));
        ReflectionTestUtils.setField(profile, "id", id);
        return profile;
    }

    private RepairRequest listing(Long id, String title, String description, Set<String> tags, CustomerProfile owner) {
        RepairRequest listing = new RepairRequest(title, description, new LinkedHashSet<>(tags), owner);
        ReflectionTestUtils.setField(listing, "id", id);
        return listing;
    }
}
