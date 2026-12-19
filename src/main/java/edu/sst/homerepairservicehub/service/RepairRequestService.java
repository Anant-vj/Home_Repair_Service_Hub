package edu.sst.homerepairservicehub.service;

import edu.sst.homerepairservicehub.dto.RepairRequestCreateRequest;
import edu.sst.homerepairservicehub.dto.RepairRequestPatchRequest;
import edu.sst.homerepairservicehub.dto.RepairRequestReplaceRequest;
import edu.sst.homerepairservicehub.dto.RepairRequestResponse;
import edu.sst.homerepairservicehub.entity.CustomerProfile;
import edu.sst.homerepairservicehub.entity.RepairRequest;
import edu.sst.homerepairservicehub.repository.CustomerProfileRepository;
import edu.sst.homerepairservicehub.repository.RepairRequestRepository;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
public class RepairRequestService {

    private final RepairRequestRepository repairRequestRepository;
    private final CustomerProfileRepository customerProfileRepository;

    public RepairRequestService(
            RepairRequestRepository repairRequestRepository,
            CustomerProfileRepository customerProfileRepository
    ) {
        this.repairRequestRepository = repairRequestRepository;
        this.customerProfileRepository = customerProfileRepository;
    }

    @Transactional
    public RepairRequestResponse create(RepairRequestCreateRequest request) {
        String title = normalizeRequiredText(request.title(), "title", 200);
        String description = normalizeRequiredText(request.description(), "description", 2000);
        Set<String> tags = normalizeTags(request.tags());
        CustomerProfile owner = getOwnerOrThrow(request.ownerId());

        RepairRequest listing = new RepairRequest(title, description, tags, owner);
        RepairRequest saved = repairRequestRepository.saveAndFlush(listing);
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<RepairRequestResponse> findAll() {
        return repairRequestRepository.findAll(Sort.by(Sort.Direction.ASC, "id"))
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public RepairRequestResponse findById(Long id) {
        RepairRequest listing = getListingOrThrow(id);
        return toResponse(listing);
    }

    @Transactional
    public RepairRequestResponse replace(Long id, RepairRequestReplaceRequest request) {
        RepairRequest listing = getListingOrThrow(id);

        String title = normalizeRequiredText(request.title(), "title", 200);
        String description = normalizeRequiredText(request.description(), "description", 2000);
        Set<String> tags = normalizeTags(request.tags());
        CustomerProfile owner = getOwnerOrThrow(request.ownerId());

        listing.setTitle(title);
        listing.setDescription(description);
        listing.setTags(tags);
        listing.setOwner(owner);

        RepairRequest saved = repairRequestRepository.saveAndFlush(listing);
        return toResponse(saved);
    }

    @Transactional
    public RepairRequestResponse patch(Long id, RepairRequestPatchRequest request) {
        if (request == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Request body must not be null");
        }

        RepairRequest listing = getListingOrThrow(id);

        if (request.isTitleProvided()) {
            listing.setTitle(normalizeRequiredText(request.getTitle(), "title", 200));
        }

        if (request.isDescriptionProvided()) {
            listing.setDescription(normalizeRequiredText(request.getDescription(), "description", 2000));
        }

        if (request.isTagsProvided()) {
            listing.setTags(normalizeTags(request.getTags()));
        }

        if (request.isOwnerIdProvided()) {
            Long ownerId = request.getOwnerId();
            if (ownerId == null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "ownerId must not be null");
            }
            if (ownerId <= 0) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "ownerId must be a positive number");
            }
            listing.setOwner(getOwnerOrThrow(ownerId));
        }

        RepairRequest saved = repairRequestRepository.saveAndFlush(listing);
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<RepairRequestResponse> searchByTag(String tag) {
        if (tag == null || tag.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "tag query parameter must not be blank");
        }
        return repairRequestRepository.findDistinctByTag(tag.trim())
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<RepairRequestResponse> findByOwnerId(Long ownerId) {
        if (!customerProfileRepository.existsById(ownerId)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Customer profile not found: " + ownerId
            );
        }
        return repairRequestRepository.findByOwner_Id(ownerId)
                .stream()
                .sorted(Comparator.comparing(RepairRequest::getId))
                .map(this::toResponse)
                .toList();
    }

    private RepairRequest getListingOrThrow(Long id) {
        return repairRequestRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Repair request not found: " + id
                ));
    }

    private CustomerProfile getOwnerOrThrow(Long ownerId) {
        if (ownerId == null || ownerId <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "ownerId must be a positive number");
        }
        return customerProfileRepository.findById(ownerId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Customer profile not found: " + ownerId
                ));
    }

    private String normalizeRequiredText(String value, String fieldName, int maxLength) {
        if (value == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, fieldName + " must not be null");
        }
        String trimmed = value.trim();
        if (trimmed.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, fieldName + " must not be blank");
        }
        if (trimmed.length() > maxLength) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    fieldName + " must be at most " + maxLength + " characters"
            );
        }
        return trimmed;
    }

    private Set<String> normalizeTags(List<String> rawTags) {
        if (rawTags == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "tags must not be null");
        }
        if (rawTags.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "tags must contain at least one tag");
        }

        Set<String> normalized = new LinkedHashSet<>();
        Set<String> seenLower = new HashSet<>();
        for (String tag : rawTags) {
            if (tag == null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "tags must not contain null values");
            }
            String trimmed = tag.trim();
            if (trimmed.isEmpty()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "tags must not contain blank values");
            }
            if (trimmed.length() > 100) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "each tag must be at most 100 characters");
            }
            if (seenLower.add(trimmed.toLowerCase(Locale.ROOT))) {
                normalized.add(trimmed);
            }
        }
        return normalized;
    }

    private RepairRequestResponse toResponse(RepairRequest listing) {
        return new RepairRequestResponse(
                listing.getId(),
                listing.getTitle(),
                listing.getDescription(),
                List.copyOf(listing.getTags()),
                listing.getOwner().getId()
        );
    }
}
