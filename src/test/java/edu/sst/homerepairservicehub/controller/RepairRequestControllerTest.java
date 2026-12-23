package edu.sst.homerepairservicehub.controller;

import edu.sst.homerepairservicehub.dto.RepairRequestPageResponse;
import edu.sst.homerepairservicehub.dto.RepairRequestPatchRequest;
import edu.sst.homerepairservicehub.dto.RepairRequestResponse;
import edu.sst.homerepairservicehub.exception.CustomerProfileNotFoundException;
import edu.sst.homerepairservicehub.exception.RepairRequestNotFoundException;
import edu.sst.homerepairservicehub.service.RepairRequestService;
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
    void createReturnsCreatedWithDtoBodyAndAllowsEmptyTags() throws Exception {
        RepairRequestResponse created = new RepairRequestResponse(
                10L,
                "Leaking kitchen tap",
                "Kitchen tap leaks at the base",
                List.of(),
                1L
        );
        when(repairRequestService.create(any())).thenReturn(created);

        mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Leaking kitchen tap",
                                  "description": "Kitchen tap leaks at the base",
                                  "tags": [],
                                  "ownerId": 1
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.title").value("Leaking kitchen tap"))
                .andExpect(jsonPath("$.tags").isEmpty())
                .andExpect(jsonPath("$.ownerId").value(1));
    }

    @Test
    void createRejectsInvalidFieldsWithStructuredErrorResponse() throws Exception {
        mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "  x  ",
                                  "description": " hi ",
                                  "tags": ["%s"],
                                  "ownerId": 0
                                }
                                """.formatted("t".repeat(41))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errors.title").exists())
                .andExpect(jsonPath("$.errors.description").exists())
                .andExpect(jsonPath("$.errors['tags[0]']").exists())
                .andExpect(jsonPath("$.errors.ownerId").exists());

        verifyNoInteractions(repairRequestService);
    }

    @Test
    void findAllFindByOwnerIdAndSearchReturnPagedResponsesAndValidateParams() throws Exception {
        RepairRequestResponse item = new RepairRequestResponse(
                10L,
                "Leaking kitchen tap",
                "Kitchen tap leaks at the base",
                List.of("plumbing"),
                1L
        );
        RepairRequestPageResponse singleItemPage = new RepairRequestPageResponse(
                List.of(item), 0, 10, 1L, 1, true, true
        );
        RepairRequestPageResponse emptyPage = new RepairRequestPageResponse(
                List.of(), 0, 10, 0L, 0, true, true
        );
        when(repairRequestService.findAll(0, 10)).thenReturn(singleItemPage);
        when(repairRequestService.findByOwnerId(1L, 0, 10)).thenReturn(singleItemPage);
        when(repairRequestService.findByOwnerId(99L, 0, 10))
                .thenThrow(new CustomerProfileNotFoundException(99L));
        when(repairRequestService.searchByTag("electrical", 0, 10)).thenReturn(emptyPage);

        mockMvc.perform(get("/api/listings"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(10))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.totalPages").value(1));

        mockMvc.perform(get("/api/listings/by-owner/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].ownerId").value(1))
                .andExpect(jsonPath("$.first").value(true))
                .andExpect(jsonPath("$.last").value(true));

        mockMvc.perform(get("/api/listings/by-owner/0"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.ownerId").exists());

        mockMvc.perform(get("/api/listings/by-owner/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.errors").isEmpty());

        mockMvc.perform(get("/api/listings/search").param("tag", "electrical"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isEmpty())
                .andExpect(jsonPath("$.totalPages").value(0))
                .andExpect(jsonPath("$.first").value(true))
                .andExpect(jsonPath("$.last").value(true));

        mockMvc.perform(get("/api/listings/search"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.tag").exists());
    }

    @Test
    void findByIdValidatesPositiveIdAndReturnsNotFound() throws Exception {
        when(repairRequestService.findById(99L))
                .thenThrow(new RepairRequestNotFoundException(99L));

        mockMvc.perform(get("/api/listings/0"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.id").exists());

        mockMvc.perform(get("/api/listings/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.errors").isEmpty());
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
    void patchTracksExplicitNullSeparatelyAndAllowsNoOp() throws Exception {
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

        mockMvc.perform(patch("/api/listings/10")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isOk());
    }
}
