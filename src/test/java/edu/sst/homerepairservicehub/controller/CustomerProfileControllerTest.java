package edu.sst.homerepairservicehub.controller;

import edu.sst.homerepairservicehub.dto.CustomerProfilePatchRequest;
import edu.sst.homerepairservicehub.dto.CustomerProfileResponse;
import edu.sst.homerepairservicehub.service.CustomerProfileService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(CustomerProfileController.class)
class CustomerProfileControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CustomerProfileService customerProfileService;

    @Test
    void createReturnsCreatedWithDtoBody() throws Exception {
        CustomerProfileResponse created = new CustomerProfileResponse(
                1L,
                "Sam Patel",
                "sam@example.test",
                "Customer in North District",
                List.of("north-district")
        );
        when(customerProfileService.create(any())).thenReturn(created);

        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Sam Patel",
                                  "email": "sam@example.test",
                                  "description": "Customer in North District",
                                  "tags": ["north-district"]
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("Sam Patel"))
                .andExpect(jsonPath("$.email").value("sam@example.test"))
                .andExpect(jsonPath("$.description").value("Customer in North District"))
                .andExpect(jsonPath("$.tags[0]").value("north-district"));
    }

    @Test
    void createReturnsBadRequestForInvalidEmail() throws Exception {
        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Sam Patel",
                                  "email": "not-an-email",
                                  "description": "Customer in North District",
                                  "tags": ["north-district"]
                                }
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createReturnsConflictWhenServiceReportsDuplicateEmail() throws Exception {
        when(customerProfileService.create(any()))
                .thenThrow(new ResponseStatusException(HttpStatus.CONFLICT, "Contact email is already in use"));

        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Sam Patel",
                                  "email": "sam@example.test",
                                  "description": "Customer in North District",
                                  "tags": ["north-district"]
                                }
                                """))
                .andExpect(status().isConflict());
    }

    @Test
    void findAllAndSearchReturnEmptyArrayWhenNoMatches() throws Exception {
        when(customerProfileService.findAll()).thenReturn(List.of());
        when(customerProfileService.searchByTag("unknown")).thenReturn(List.of());

        mockMvc.perform(get("/api/profiles"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$").isEmpty());

        mockMvc.perform(get("/api/profiles/search").param("tag", "unknown"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$").isEmpty());
    }

    @Test
    void searchWithoutTagReturnsBadRequest() throws Exception {
        mockMvc.perform(get("/api/profiles/search"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void findByIdReturnsNotFoundWhenMissing() throws Exception {
        when(customerProfileService.findById(99L))
                .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "Customer profile not found: 99"));

        mockMvc.perform(get("/api/profiles/99"))
                .andExpect(status().isNotFound());
    }

    @Test
    void replaceReturnsOk() throws Exception {
        CustomerProfileResponse updated = new CustomerProfileResponse(
                1L,
                "Sam P.",
                "sam@example.test",
                "Updated North District",
                List.of("west-district")
        );
        when(customerProfileService.replace(eq(1L), any())).thenReturn(updated);

        mockMvc.perform(put("/api/profiles/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Sam P.",
                                  "email": "sam@example.test",
                                  "description": "Updated North District",
                                  "tags": ["west-district"]
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Sam P."))
                .andExpect(jsonPath("$.tags[0]").value("west-district"));
    }

    @Test
    void patchTracksExplicitNullSeparatelyFromOmittedFields() throws Exception {
        CustomerProfileResponse updated = new CustomerProfileResponse(
                1L,
                "Sam Patel",
                "sam@example.test",
                "Updated description",
                List.of("north-district")
        );
        when(customerProfileService.patch(eq(1L), any())).thenReturn(updated);

        mockMvc.perform(patch("/api/profiles/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": null,
                                  "description": "Updated description"
                                }
                                """))
                .andExpect(status().isOk());

        ArgumentCaptor<CustomerProfilePatchRequest> captor =
                ArgumentCaptor.forClass(CustomerProfilePatchRequest.class);
        verify(customerProfileService).patch(eq(1L), captor.capture());

        CustomerProfilePatchRequest sent = captor.getValue();
        assertThat(sent.isNameProvided()).isTrue();
        assertThat(sent.getName()).isNull();
        assertThat(sent.isDescriptionProvided()).isTrue();
        assertThat(sent.getDescription()).isEqualTo("Updated description");
        assertThat(sent.isEmailProvided()).isFalse();
        assertThat(sent.isTagsProvided()).isFalse();
    }
}
