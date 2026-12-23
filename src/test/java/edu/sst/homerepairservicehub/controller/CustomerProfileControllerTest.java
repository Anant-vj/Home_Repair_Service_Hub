package edu.sst.homerepairservicehub.controller;

import edu.sst.homerepairservicehub.dto.CustomerProfilePageResponse;
import edu.sst.homerepairservicehub.dto.CustomerProfilePatchRequest;
import edu.sst.homerepairservicehub.dto.CustomerProfileResponse;
import edu.sst.homerepairservicehub.exception.CustomerProfileNotFoundException;
import edu.sst.homerepairservicehub.exception.DuplicateCustomerProfileEmailException;
import edu.sst.homerepairservicehub.service.CustomerProfileService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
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
    void createReturnsCreatedWithDtoBodyAndAcceptsTrimmedBoundaryAndEmptyTags() throws Exception {
        String maxTrimmedName = "  " + "a".repeat(100) + "  ";
        CustomerProfileResponse created = new CustomerProfileResponse(
                1L,
                "a".repeat(100),
                "sam@example.test",
                "Customer in North District",
                List.of()
        );
        when(customerProfileService.create(any())).thenReturn(created);

        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "%s",
                                  "email": "sam@example.test",
                                  "description": "Customer in North District",
                                  "tags": []
                                }
                                """.formatted(maxTrimmedName)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.email").value("sam@example.test"))
                .andExpect(jsonPath("$.tags").isArray())
                .andExpect(jsonPath("$.tags").isEmpty());
    }

    @Test
    void createRejectsInvalidFieldsWithStructuredErrorResponse() throws Exception {
        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "  a  ",
                                  "email": "  sam@example.test  ",
                                  "description": " ab ",
                                  "tags": ["valid", "   "]
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.path").value("/api/profiles"))
                .andExpect(jsonPath("$.errors.name").exists())
                .andExpect(jsonPath("$.errors.email").exists())
                .andExpect(jsonPath("$.errors.description").exists())
                .andExpect(jsonPath("$.errors['tags[1]']").exists());

        verifyNoInteractions(customerProfileService);
    }

    @Test
    void createRejectsMoreThanTenTagsAndNullTags() throws Exception {
        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Sam Patel",
                                  "email": "sam@example.test",
                                  "description": "Customer in North District",
                                  "tags": ["t1","t2","t3","t4","t5","t6","t7","t8","t9","t10","t11"]
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.tags").exists());

        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Sam Patel",
                                  "email": "sam@example.test",
                                  "description": "Customer in North District",
                                  "tags": null
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.tags").exists());
    }

    @Test
    void createReturnsConflictForDuplicateEmail() throws Exception {
        when(customerProfileService.create(any()))
                .thenThrow(new DuplicateCustomerProfileEmailException("sam@example.test"));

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
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.path").value("/api/profiles"))
                .andExpect(jsonPath("$.errors").isEmpty());
    }

    @Test
    void findAllAndSearchReturnPageResponseAndValidatePagingAndTag() throws Exception {
        CustomerProfilePageResponse emptyPage = new CustomerProfilePageResponse(
                List.of(), 0, 10, 0L, 0, true, true
        );
        when(customerProfileService.findAll(0, 10)).thenReturn(emptyPage);
        when(customerProfileService.searchByTag("unknown", 0, 10)).thenReturn(emptyPage);

        mockMvc.perform(get("/api/profiles"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.content").isEmpty())
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(10))
                .andExpect(jsonPath("$.totalElements").value(0))
                .andExpect(jsonPath("$.totalPages").value(0))
                .andExpect(jsonPath("$.first").value(true))
                .andExpect(jsonPath("$.last").value(true));

        mockMvc.perform(get("/api/profiles/search").param("tag", "unknown"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isEmpty())
                .andExpect(jsonPath("$.totalPages").value(0));

        mockMvc.perform(get("/api/profiles").param("page", "-1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errors.page").exists());

        mockMvc.perform(get("/api/profiles").param("size", "101"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.size").exists());

        mockMvc.perform(get("/api/profiles").param("page", "abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.page").exists());

        mockMvc.perform(get("/api/profiles/search"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.tag").exists());

        mockMvc.perform(get("/api/profiles/search").param("tag", "   "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.tag").exists());

        mockMvc.perform(get("/api/profiles/search").param("tag", "a".repeat(41)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.tag").exists());
    }

    @Test
    void findByIdValidatesPositiveNumericIdAndReturnsNotFoundWhenMissing() throws Exception {
        when(customerProfileService.findById(99L))
                .thenThrow(new CustomerProfileNotFoundException(99L));

        mockMvc.perform(get("/api/profiles/0"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.id").exists());

        mockMvc.perform(get("/api/profiles/-5"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.id").exists());

        mockMvc.perform(get("/api/profiles/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.id").exists());

        mockMvc.perform(get("/api/profiles/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.errors").isEmpty());
    }

    @Test
    void replaceReturnsOkAndAllowsEmptyTags() throws Exception {
        CustomerProfileResponse updated = new CustomerProfileResponse(
                1L,
                "Sam P.",
                "sam@example.test",
                "Updated North District",
                List.of()
        );
        when(customerProfileService.replace(eq(1L), any())).thenReturn(updated);

        mockMvc.perform(put("/api/profiles/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Sam P.",
                                  "email": "sam@example.test",
                                  "description": "Updated North District",
                                  "tags": []
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Sam P."))
                .andExpect(jsonPath("$.tags").isEmpty());
    }

    @Test
    void patchTracksExplicitNullAllowsEmptyObjectAndValidatesBody() throws Exception {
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

        mockMvc.perform(patch("/api/profiles/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isOk());

        mockMvc.perform(patch("/api/profiles/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"tags": ["ok", " "]}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors['tags[1]']").exists());
    }

    @Test
    void malformedJsonMethodNotAllowedUnsupportedMediaTypeAndUnexpectedErrorAreHandled() throws Exception {
        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{invalid json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Malformed JSON request body"))
                .andExpect(jsonPath("$.errors").isEmpty());

        mockMvc.perform(delete("/api/profiles/1"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.status").value(405))
                .andExpect(jsonPath("$.errors").isEmpty());

        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.TEXT_PLAIN)
                        .content("plain text"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.status").value(415))
                .andExpect(jsonPath("$.errors").isEmpty());

        when(customerProfileService.findById(77L))
                .thenThrow(new RuntimeException("sensitive internal stack message"));

        mockMvc.perform(get("/api/profiles/77"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.status").value(500))
                .andExpect(jsonPath("$.message").value("Internal server error"))
                .andExpect(jsonPath("$.path").value("/api/profiles/77"))
                .andExpect(jsonPath("$.errors").isEmpty());
    }
}
