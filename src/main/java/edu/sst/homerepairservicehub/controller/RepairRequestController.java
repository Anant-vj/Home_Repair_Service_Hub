package edu.sst.homerepairservicehub.controller;

import edu.sst.homerepairservicehub.dto.RepairRequestCreateRequest;
import edu.sst.homerepairservicehub.dto.RepairRequestPageResponse;
import edu.sst.homerepairservicehub.dto.RepairRequestPatchRequest;
import edu.sst.homerepairservicehub.dto.RepairRequestReplaceRequest;
import edu.sst.homerepairservicehub.dto.RepairRequestResponse;
import edu.sst.homerepairservicehub.service.RepairRequestService;
import edu.sst.homerepairservicehub.validation.TrimmedSize;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/listings")
public class RepairRequestController {

    private final RepairRequestService repairRequestService;

    public RepairRequestController(RepairRequestService repairRequestService) {
        this.repairRequestService = repairRequestService;
    }

    @PostMapping
    public ResponseEntity<RepairRequestResponse> create(
            @Valid @RequestBody RepairRequestCreateRequest request
    ) {
        RepairRequestResponse created = repairRequestService.create(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping
    public RepairRequestPageResponse findAll(
            @RequestParam(defaultValue = "0")
            @Min(value = 0, message = "page must be at least 0")
            int page,
            @RequestParam(defaultValue = "10")
            @Min(value = 1, message = "size must be between 1 and 100")
            @Max(value = 100, message = "size must be between 1 and 100")
            int size
    ) {
        return repairRequestService.findAll(page, size);
    }

    @GetMapping("/{id}")
    public RepairRequestResponse findById(
            @PathVariable
            @Positive(message = "id must be a positive number")
            Long id
    ) {
        return repairRequestService.findById(id);
    }

    @PutMapping("/{id}")
    public RepairRequestResponse replace(
            @PathVariable
            @Positive(message = "id must be a positive number")
            Long id,
            @Valid @RequestBody RepairRequestReplaceRequest request
    ) {
        return repairRequestService.replace(id, request);
    }

    @PatchMapping("/{id}")
    public RepairRequestResponse patch(
            @PathVariable
            @Positive(message = "id must be a positive number")
            Long id,
            @Valid @RequestBody RepairRequestPatchRequest request
    ) {
        return repairRequestService.patch(id, request);
    }

    @GetMapping("/search")
    public RepairRequestPageResponse searchByTag(
            @RequestParam
            @NotBlank(message = "tag must not be blank")
            @TrimmedSize(min = 1, max = 40, message = "tag must be between 1 and 40 characters after trimming")
            String tag,
            @RequestParam(defaultValue = "0")
            @Min(value = 0, message = "page must be at least 0")
            int page,
            @RequestParam(defaultValue = "10")
            @Min(value = 1, message = "size must be between 1 and 100")
            @Max(value = 100, message = "size must be between 1 and 100")
            int size
    ) {
        return repairRequestService.searchByTag(tag, page, size);
    }

    @GetMapping("/by-owner/{ownerId}")
    public RepairRequestPageResponse findByOwnerId(
            @PathVariable
            @Positive(message = "ownerId must be a positive number")
            Long ownerId,
            @RequestParam(defaultValue = "0")
            @Min(value = 0, message = "page must be at least 0")
            int page,
            @RequestParam(defaultValue = "10")
            @Min(value = 1, message = "size must be between 1 and 100")
            @Max(value = 100, message = "size must be between 1 and 100")
            int size
    ) {
        return repairRequestService.findByOwnerId(ownerId, page, size);
    }
}
