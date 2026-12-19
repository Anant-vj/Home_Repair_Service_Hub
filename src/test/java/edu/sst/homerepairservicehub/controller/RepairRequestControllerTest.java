package edu.sst.homerepairservicehub.controller;

import edu.sst.homerepairservicehub.dto.RepairRequestPatchRequest;
import edu.sst.homerepairservicehub.dto.RepairRequestResponse;
import edu.sst.homerepairservicehub.service.RepairRequestService;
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

@WebMvcTest(RepairRequestController.class)
class RepairRequestControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private RepairRequestService repairRequestService;

    @Test
    void createReturnsCreatedWithDtoBody() throws Exception {
        RepairRequestResponse created = new RepairRequestResponse(
                10L,
                "Leaking kitchen tap",
                "Kitchen tap leaks at the base",
                List.of("plumbing"),
                1L
        );
        when(repairRequestService.create(any())).thenReturn(created);

        mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Leaking kitchen tap",
                                  "description": "Kitchen tap leaks at the base",
                                  "tags": ["plumbing"],
                                  "ownerId": 1
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.title").value("Leaking kitchen tap"))
                .andExpect(jsonPath("$.description").value("Kitchen tap leaks at the base"))
                .andExpect(jsonPath("$.tags[0]").value("plumbing"))
                .andExpect(jsonPath("$.ownerId").value(1));
    }

    @Test
    void createReturnsBadRequestWhenTagsEmptyOrOwnerMissing() throws Exception {
        mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Leaking kitchen tap",
                                  "description": "Kitchen tap leaks at the base",
                                  "tags": []
                                }
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void findByOwnerIdReturnsListingsOrNotFound() throws Exception {
        RepairRequestResponse item = new RepairRequestResponse(
                10L,
                "Leaking kitchen tap",
                "Kitchen tap leaks at the base",
                List.of("plumbing"),
                1L
        );
        when(repairRequestService.findByOwnerId(1L)).thenReturn(List.of(item));
        when(repairRequestService.findByOwnerId(99L))
                .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "Customer profile not found: 99"));

        mockMvc.perform(get("/api/listings/by-owner/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(10))
                .andExpect(jsonPath("$[0].ownerId").value(1));

        mockMvc.perform(get("/api/listings/by-owner/99"))
                .andExpect(status().isNotFound());
    }

    @Test
    void searchReturnsEmptyArrayWhenNoMatchesAndBadRequestWhenParamMissing() throws Exception {
        when(repairRequestService.searchByTag("electrical")).thenReturn(List.of());

        mockMvc.perform(get("/api/listings/search").param("tag", "electrical"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$").isEmpty());

        mockMvc.perform(get("/api/listings/search"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void replaceReturnsOk() throws Exception {
        RepairRequestResponse updated = new RepairRequestResponse(
                10L,
                "Kitchen sink leak",
                "Updated description",
                List.of("plumbing"),
                1L
        );
        when(repairRequestService.replace(eq(10L), any())).thenReturn(updated);

        mockMvc.perform(put("/api/listings/10")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Kitchen sink leak",
                                  "description": "Updated description",
                                  "tags": ["plumbing"],
                                  "ownerId": 1
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Kitchen sink leak"));
    }

    @Test
    void patchTracksExplicitNullSeparatelyFromOmittedFields() throws Exception {
        RepairRequestResponse updated = new RepairRequestResponse(
                10L,
                "Leaking kitchen tap",
                "Updated description",
                List.of("plumbing"),
                1L
        );
        when(repairRequestService.patch(eq(10L), any())).thenReturn(updated);

        mockMvc.perform(patch("/api/listings/10")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "ownerId": null,
                                  "description": "Updated description"
                                }
                                """))
                .andExpect(status().isOk());

        ArgumentCaptor<RepairRequestPatchRequest> captor =
                ArgumentCaptor.forClass(RepairRequestPatchRequest.class);
        verify(repairRequestService).patch(eq(10L), captor.capture());

        RepairRequestPatchRequest sent = captor.getValue();
        assertThat(sent.isOwnerIdProvided()).isTrue();
        assertThat(sent.getOwnerId()).isNull();
        assertThat(sent.isDescriptionProvided()).isTrue();
        assertThat(sent.getDescription()).isEqualTo("Updated description");
        assertThat(sent.isTitleProvided()).isFalse();
        assertThat(sent.isTagsProvided()).isFalse();
    }
}
