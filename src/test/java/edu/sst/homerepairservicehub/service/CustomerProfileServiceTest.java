package edu.sst.homerepairservicehub.service;

import edu.sst.homerepairservicehub.dto.CustomerProfileCreateRequest;
import edu.sst.homerepairservicehub.dto.CustomerProfilePatchRequest;
import edu.sst.homerepairservicehub.dto.CustomerProfileReplaceRequest;
import edu.sst.homerepairservicehub.dto.CustomerProfileResponse;
import edu.sst.homerepairservicehub.entity.CustomerProfile;
import edu.sst.homerepairservicehub.repository.CustomerProfileRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;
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
    void createNormalizesEmailAndDeduplicatesTags() {
        CustomerProfileCreateRequest request = new CustomerProfileCreateRequest(
                "  Sam Patel  ",
                "  SAM@Example.Test ",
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
    void createThrowsConflictWhenEmailAlreadyExists() {
        CustomerProfile existing = profile(1L, "Sam Patel", "sam@example.test", "North", Set.of("north-district"));
        when(customerProfileRepository.findByEmailIgnoreCase("sam@example.test"))
                .thenReturn(Optional.of(existing));

        CustomerProfileCreateRequest request = new CustomerProfileCreateRequest(
                "Another Sam",
                "SAM@example.test",
                "South District",
                List.of("south-district")
        );

        assertThatThrownBy(() -> service.create(request))
                .isInstanceOf(ResponseStatusException.class)
                .extracting(ex -> ((ResponseStatusException) ex).getStatusCode())
                .isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    void findAllReturnsSortedProfiles() {
        CustomerProfile first = profile(1L, "Sam Patel", "sam@example.test", "North", Set.of("north-district"));
        when(customerProfileRepository.findAll(Sort.by(Sort.Direction.ASC, "id")))
                .thenReturn(List.of(first));

        List<CustomerProfileResponse> results = service.findAll();

        assertThat(results).hasSize(1);
        assertThat(results.get(0).email()).isEqualTo("sam@example.test");
    }

    @Test
    void findByIdThrowsNotFoundWhenMissing() {
        when(customerProfileRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findById(99L))
                .isInstanceOf(ResponseStatusException.class)
                .extracting(ex -> ((ResponseStatusException) ex).getStatusCode())
                .isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void replaceAllowsKeepingOwnEmailAndPreservesId() {
        CustomerProfile existing = profile(5L, "Sam Patel", "sam@example.test", "North", Set.of("north-district"));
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
        assertThat(response.description()).isEqualTo("Updated North District");
        assertThat(response.tags()).containsExactly("west-district");
    }

    @Test
    void patchSingleFieldPreservesOtherFields() {
        CustomerProfile existing = profile(1L, "Sam Patel", "sam@example.test", "North", Set.of("north-district"));
        when(customerProfileRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(customerProfileRepository.saveAndFlush(existing)).thenReturn(existing);

        CustomerProfilePatchRequest patch = new CustomerProfilePatchRequest();
        patch.setDescription("Customer in North District near Riverside");

        CustomerProfileResponse response = service.patch(1L, patch);

        assertThat(response.id()).isEqualTo(1L);
        assertThat(response.name()).isEqualTo("Sam Patel");
        assertThat(response.email()).isEqualTo("sam@example.test");
        assertThat(response.description()).isEqualTo("Customer in North District near Riverside");
        assertThat(response.tags()).containsExactly("north-district");
    }

    @Test
    void patchRejectsExplicitNullWithBadRequest() {
        CustomerProfile existing = profile(1L, "Sam Patel", "sam@example.test", "North", Set.of("north-district"));
        when(customerProfileRepository.findById(1L)).thenReturn(Optional.of(existing));

        CustomerProfilePatchRequest patch = new CustomerProfilePatchRequest();
        patch.setName(null);

        assertThatThrownBy(() -> service.patch(1L, patch))
                .isInstanceOf(ResponseStatusException.class)
                .extracting(ex -> ((ResponseStatusException) ex).getStatusCode())
                .isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void searchByTagTrimsAndRejectsBlank() {
        CustomerProfile existing = profile(1L, "Sam Patel", "sam@example.test", "North", Set.of("north-district"));
        when(customerProfileRepository.findDistinctByTag("North-District")).thenReturn(List.of(existing));

        List<CustomerProfileResponse> results = service.searchByTag("  North-District  ");
        assertThat(results).hasSize(1);
        verify(customerProfileRepository).findDistinctByTag("North-District");

        assertThatThrownBy(() -> service.searchByTag("   "))
                .isInstanceOf(ResponseStatusException.class)
                .extracting(ex -> ((ResponseStatusException) ex).getStatusCode())
                .isEqualTo(HttpStatus.BAD_REQUEST);
    }

    private CustomerProfile profile(Long id, String name, String email, String description, Set<String> tags) {
        CustomerProfile profile = new CustomerProfile(name, email, description, new LinkedHashSet<>(tags));
        ReflectionTestUtils.setField(profile, "id", id);
        return profile;
    }
}
