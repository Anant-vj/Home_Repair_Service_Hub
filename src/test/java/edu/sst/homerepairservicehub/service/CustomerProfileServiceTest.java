package edu.sst.homerepairservicehub.service;

import edu.sst.homerepairservicehub.dto.CustomerProfileCreateRequest;
import edu.sst.homerepairservicehub.dto.CustomerProfilePageResponse;
import edu.sst.homerepairservicehub.dto.CustomerProfilePatchRequest;
import edu.sst.homerepairservicehub.dto.CustomerProfileReplaceRequest;
import edu.sst.homerepairservicehub.dto.CustomerProfileResponse;
import edu.sst.homerepairservicehub.entity.CustomerProfile;
import edu.sst.homerepairservicehub.exception.CustomerProfileNotFoundException;
import edu.sst.homerepairservicehub.exception.DuplicateCustomerProfileEmailException;
import edu.sst.homerepairservicehub.exception.InvalidRequestException;
import edu.sst.homerepairservicehub.repository.CustomerProfileRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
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
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CustomerProfileServiceTest {

    @Mock
    private CustomerProfileRepository customerProfileRepository;

    private CustomerProfileService service;

    @BeforeEach
    void setUp() {
        service = new CustomerProfileService(customerProfileRepository);
    }

    @Test
    void createNormalizesFieldsAndDeduplicatesTags() {
        CustomerProfileCreateRequest request = new CustomerProfileCreateRequest(
                "  Sam Patel  ",
                "SAM@Example.Test",
                "  Customer in North District  ",
                List.of("North-District", "north-district", " residential ")
        );

        when(customerProfileRepository.findByEmailIgnoreCase("sam@example.test"))
                .thenReturn(Optional.empty());
        when(customerProfileRepository.saveAndFlush(any(CustomerProfile.class)))
                .thenAnswer(invocation -> {
                    CustomerProfile profile = invocation.getArgument(0);
                    ReflectionTestUtils.setField(profile, "id", 1L);
                    return profile;
                });

        CustomerProfileResponse response = service.create(request);

        assertThat(response.id()).isEqualTo(1L);
        assertThat(response.name()).isEqualTo("Sam Patel");
        assertThat(response.email()).isEqualTo("sam@example.test");
        assertThat(response.description()).isEqualTo("Customer in North District");
        assertThat(response.tags()).containsExactly("North-District", "residential");
    }

    @Test
    void createAllowsEmptyTagsArray() {
        CustomerProfileCreateRequest request = new CustomerProfileCreateRequest(
                "Sam Patel",
                "sam@example.test",
                "Customer in North District",
                List.of()
        );

        when(customerProfileRepository.findByEmailIgnoreCase("sam@example.test"))
                .thenReturn(Optional.empty());
        when(customerProfileRepository.saveAndFlush(any(CustomerProfile.class)))
                .thenAnswer(invocation -> {
                    CustomerProfile profile = invocation.getArgument(0);
                    ReflectionTestUtils.setField(profile, "id", 1L);
                    return profile;
                });

        CustomerProfileResponse response = service.create(request);
        assertThat(response.tags()).isEmpty();
    }

    @Test
    void createThrowsDuplicateEmailExceptionOnCaseInsensitiveConflict() {
        CustomerProfile existing = profile(1L, "Sam Patel", "sam@example.test", "North District", Set.of("north-district"));
        when(customerProfileRepository.findByEmailIgnoreCase("sam@example.test"))
                .thenReturn(Optional.of(existing));

        CustomerProfileCreateRequest request = new CustomerProfileCreateRequest(
                "Another Sam",
                "SAM@example.test",
                "South District",
                List.of("south-district")
        );

        assertThatThrownBy(() -> service.create(request))
                .isInstanceOf(DuplicateCustomerProfileEmailException.class)
                .hasMessageContaining("sam@example.test");
    }

    @Test
    void findAllReturnsSortedPageResponse() {
        CustomerProfile first = profile(1L, "Sam Patel", "sam@example.test", "North District", Set.of("north-district"));
        Pageable expectedPageable = PageRequest.of(0, 2, Sort.by(Sort.Direction.ASC, "id"));
        Page<CustomerProfile> page = new PageImpl<>(List.of(first), expectedPageable, 5);
        when(customerProfileRepository.findAll(expectedPageable)).thenReturn(page);

        CustomerProfilePageResponse response = service.findAll(0, 2);

        assertThat(response.content()).hasSize(1);
        assertThat(response.page()).isEqualTo(0);
        assertThat(response.size()).isEqualTo(2);
        assertThat(response.totalElements()).isEqualTo(5L);
        assertThat(response.totalPages()).isEqualTo(3);
        assertThat(response.first()).isTrue();
        assertThat(response.last()).isFalse();
    }

    @Test
    void findAllNoMatchesForcesFirstAndLastTrueEvenForHigherPage() {
        Pageable expectedPageable = PageRequest.of(2, 10, Sort.by(Sort.Direction.ASC, "id"));
        Page<CustomerProfile> emptyPage = new PageImpl<>(List.of(), expectedPageable, 0);
        when(customerProfileRepository.findAll(expectedPageable)).thenReturn(emptyPage);

        CustomerProfilePageResponse response = service.findAll(2, 10);

        assertThat(response.content()).isEmpty();
        assertThat(response.page()).isEqualTo(2);
        assertThat(response.size()).isEqualTo(10);
        assertThat(response.totalElements()).isEqualTo(0L);
        assertThat(response.totalPages()).isEqualTo(0);
        assertThat(response.first()).isTrue();
        assertThat(response.last()).isTrue();
    }

    @Test
    void findAllOutOfRangeNonEmptyPagePreservesTotalsAndFlags() {
        Pageable expectedPageable = PageRequest.of(5, 2, Sort.by(Sort.Direction.ASC, "id"));
        Page<CustomerProfile> page = new PageImpl<>(List.of(), expectedPageable, 5);
        when(customerProfileRepository.findAll(expectedPageable)).thenReturn(page);

        CustomerProfilePageResponse response = service.findAll(5, 2);

        assertThat(response.content()).isEmpty();
        assertThat(response.totalElements()).isEqualTo(5L);
        assertThat(response.totalPages()).isEqualTo(3);
        assertThat(response.first()).isFalse();
        assertThat(response.last()).isTrue();
    }

    @Test
    void findByIdThrowsNotFoundOrInvalidRequest() {
        when(customerProfileRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findById(99L))
                .isInstanceOf(CustomerProfileNotFoundException.class);
        assertThatThrownBy(() -> service.findById(0L))
                .isInstanceOf(InvalidRequestException.class);
    }

    @Test
    void replaceAllowsKeepingOwnEmailAndPreservesId() {
        CustomerProfile existing = profile(5L, "Sam Patel", "sam@example.test", "North District", Set.of("north-district"));
        when(customerProfileRepository.findById(5L)).thenReturn(Optional.of(existing));
        when(customerProfileRepository.findByEmailIgnoreCase("sam@example.test")).thenReturn(Optional.of(existing));
        when(customerProfileRepository.saveAndFlush(existing)).thenReturn(existing);

        CustomerProfileReplaceRequest request = new CustomerProfileReplaceRequest(
                "Sam P.",
                "SAM@example.test",
                "Updated North District",
                List.of("west-district")
        );

        CustomerProfileResponse response = service.replace(5L, request);

        assertThat(response.id()).isEqualTo(5L);
        assertThat(response.name()).isEqualTo("Sam P.");
        assertThat(response.email()).isEqualTo("sam@example.test");
        assertThat(response.tags()).containsExactly("west-district");
    }

    @Test
    void patchSingleFieldPreservesOtherFieldsAndEmptyArrayClearsTags() {
        CustomerProfile existing = profile(1L, "Sam Patel", "sam@example.test", "North District", Set.of("north-district"));
        when(customerProfileRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(customerProfileRepository.saveAndFlush(existing)).thenReturn(existing);

        CustomerProfilePatchRequest patchDesc = new CustomerProfilePatchRequest();
        patchDesc.setDescription("Customer in North District near Riverside");

        CustomerProfileResponse response = service.patch(1L, patchDesc);
        assertThat(response.name()).isEqualTo("Sam Patel");
        assertThat(response.email()).isEqualTo("sam@example.test");
        assertThat(response.description()).isEqualTo("Customer in North District near Riverside");
        assertThat(response.tags()).containsExactly("north-district");

        CustomerProfilePatchRequest clearTags = new CustomerProfilePatchRequest();
        clearTags.setTags(List.of());
        CustomerProfileResponse cleared = service.patch(1L, clearTags);
        assertThat(cleared.tags()).isEmpty();

        CustomerProfilePatchRequest noOp = new CustomerProfilePatchRequest();
        CustomerProfileResponse unchanged = service.patch(1L, noOp);
        assertThat(unchanged.name()).isEqualTo("Sam Patel");
        assertThat(unchanged.tags()).isEmpty();
    }

    @Test
    void patchRejectsExplicitNullWithFieldErrorDetails() {
        CustomerProfile existing = profile(1L, "Sam Patel", "sam@example.test", "North District", Set.of("north-district"));
        when(customerProfileRepository.findById(1L)).thenReturn(Optional.of(existing));

        CustomerProfilePatchRequest patchNullName = new CustomerProfilePatchRequest();
        patchNullName.setName(null);

        assertThatThrownBy(() -> service.patch(1L, patchNullName))
                .isInstanceOf(InvalidRequestException.class)
                .satisfies(ex -> assertThat(((InvalidRequestException) ex).getFieldErrors()).containsKey("name"));

        CustomerProfilePatchRequest patchNullTags = new CustomerProfilePatchRequest();
        patchNullTags.setTags(null);

        assertThatThrownBy(() -> service.patch(1L, patchNullTags))
                .isInstanceOf(InvalidRequestException.class)
                .satisfies(ex -> assertThat(((InvalidRequestException) ex).getFieldErrors()).containsKey("tags"));
    }

    @Test
    void searchByTagTrimsPaginatesAndValidates() {
        CustomerProfile existing = profile(1L, "Sam Patel", "sam@example.test", "North District", Set.of("north-district"));
        Pageable pageable = PageRequest.of(0, 10, Sort.by(Sort.Direction.ASC, "id"));
        when(customerProfileRepository.findDistinctByTag(eq("North-District"), eq(pageable)))
                .thenReturn(new PageImpl<>(List.of(existing), pageable, 1));

        CustomerProfilePageResponse results = service.searchByTag("  North-District  ", 0, 10);
        assertThat(results.content()).hasSize(1);
        assertThat(results.totalElements()).isEqualTo(1L);
        verify(customerProfileRepository).findDistinctByTag("North-District", pageable);

        assertThatThrownBy(() -> service.searchByTag("   ", 0, 10))
                .isInstanceOf(InvalidRequestException.class);
        assertThatThrownBy(() -> service.searchByTag("a".repeat(41), 0, 10))
                .isInstanceOf(InvalidRequestException.class);
        assertThatThrownBy(() -> service.searchByTag("north-district", -1, 10))
                .isInstanceOf(InvalidRequestException.class);
        assertThatThrownBy(() -> service.searchByTag("north-district", 0, 101))
                .isInstanceOf(InvalidRequestException.class);
    }

    private CustomerProfile profile(Long id, String name, String email, String description, Set<String> tags) {
        CustomerProfile profile = new CustomerProfile(name, email, description, new LinkedHashSet<>(tags));
        ReflectionTestUtils.setField(profile, "id", id);
        return profile;
    }
}
