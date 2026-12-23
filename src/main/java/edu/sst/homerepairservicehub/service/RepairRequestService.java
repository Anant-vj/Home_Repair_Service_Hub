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
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
public class RepairRequestService {

    private static final int TITLE_MIN = 2;
    private static final int TITLE_MAX = 100;
    private static final int DESCRIPTION_MIN = 5;
    private static final int DESCRIPTION_MAX = 1000;
    private static final int TAGS_MAX_COUNT = 10;
    private static final int TAG_MIN = 1;
    private static final int TAG_MAX = 40;
    private static final int PAGE_SIZE_MIN = 1;
    private static final int PAGE_SIZE_MAX = 100;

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
        if (request == null) {
            throw new InvalidRequestException("Request body must not be null");
        }
        String title = normalizeRequiredText(request.title(), "title", TITLE_MIN, TITLE_MAX);
        String description = normalizeRequiredText(request.description(), "description", DESCRIPTION_MIN, DESCRIPTION_MAX);
        Set<String> tags = normalizeTags(request.tags());
        CustomerProfile owner = getOwnerOrThrow(request.ownerId());

        RepairRequest listing = new RepairRequest(title, description, tags, owner);
        RepairRequest saved = repairRequestRepository.saveAndFlush(listing);
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public RepairRequestPageResponse findAll(int page, int size) {
        Pageable pageable = createPageable(page, size);
        return toPageResponse(repairRequestRepository.findAll(pageable));
    }

    @Transactional(readOnly = true)
    public RepairRequestResponse findById(Long id) {
        validatePositiveId(id, "id");
        return toResponse(getListingOrThrow(id));
    }

    @Transactional
    public RepairRequestResponse replace(Long id, RepairRequestReplaceRequest request) {
        validatePositiveId(id, "id");
        if (request == null) {
            throw new InvalidRequestException("Request body must not be null");
        }
        RepairRequest listing = getListingOrThrow(id);

        String title = normalizeRequiredText(request.title(), "title", TITLE_MIN, TITLE_MAX);
        String description = normalizeRequiredText(request.description(), "description", DESCRIPTION_MIN, DESCRIPTION_MAX);
        Set<String> tags = normalizeTags(request.tags());
        CustomerProfile owner = getOwnerOrThrow(request.ownerId());

        listing.setTitle(title);
        listing.setDescription(description);
        listing.setTags(tags);
        listing.setOwner(owner);

        return toResponse(repairRequestRepository.saveAndFlush(listing));
    }

    @Transactional
    public RepairRequestResponse patch(Long id, RepairRequestPatchRequest request) {
        validatePositiveId(id, "id");
        if (request == null) {
            throw new InvalidRequestException("Request body must not be null");
        }

        RepairRequest listing = getListingOrThrow(id);

        if (request.isTitleProvided()) {
            listing.setTitle(normalizeRequiredText(request.getTitle(), "title", TITLE_MIN, TITLE_MAX));
        }

        if (request.isDescriptionProvided()) {
            listing.setDescription(
                    normalizeRequiredText(request.getDescription(), "description", DESCRIPTION_MIN, DESCRIPTION_MAX)
            );
        }

        if (request.isTagsProvided()) {
            listing.setTags(normalizeTags(request.getTags()));
        }

        if (request.isOwnerIdProvided()) {
            Long ownerId = request.getOwnerId();
            if (ownerId == null) {
                throw new InvalidRequestException("ownerId", "ownerId must not be null");
            }
            validatePositiveId(ownerId, "ownerId");
            listing.setOwner(getOwnerOrThrow(ownerId));
        }

        return toResponse(repairRequestRepository.saveAndFlush(listing));
    }

    @Transactional(readOnly = true)
    public RepairRequestPageResponse searchByTag(String tag, int page, int size) {
        String normalizedTag = normalizeRequiredText(tag, "tag", TAG_MIN, TAG_MAX);
        Pageable pageable = createPageable(page, size);
        return toPageResponse(repairRequestRepository.findDistinctByTag(normalizedTag, pageable));
    }

    @Transactional(readOnly = true)
    public RepairRequestPageResponse findByOwnerId(Long ownerId, int page, int size) {
        validatePositiveId(ownerId, "ownerId");
        Pageable pageable = createPageable(page, size);
        if (!customerProfileRepository.existsById(ownerId)) {
            throw new CustomerProfileNotFoundException(ownerId);
        }
        return toPageResponse(repairRequestRepository.findByOwner_Id(ownerId, pageable));
    }

    private RepairRequest getListingOrThrow(Long id) {
        return repairRequestRepository.findById(id)
                .orElseThrow(() -> new RepairRequestNotFoundException(id));
    }

    private CustomerProfile getOwnerOrThrow(Long ownerId) {
        if (ownerId == null) {
            throw new InvalidRequestException("ownerId", "ownerId must not be null");
        }
        validatePositiveId(ownerId, "ownerId");
        return customerProfileRepository.findById(ownerId)
                .orElseThrow(() -> new CustomerProfileNotFoundException(ownerId));
    }

    private Pageable createPageable(int page, int size) {
        if (page < 0) {
            throw new InvalidRequestException("page", "page must be at least 0");
        }
        if (size < PAGE_SIZE_MIN || size > PAGE_SIZE_MAX) {
            throw new InvalidRequestException("size", "size must be between 1 and 100");
        }
        return PageRequest.of(page, size, Sort.by(Sort.Direction.ASC, "id"));
    }

    private void validatePositiveId(Long id, String fieldName) {
        if (id == null || id <= 0) {
            throw new InvalidRequestException(fieldName, fieldName + " must be a positive number");
        }
    }

    private String normalizeRequiredText(String value, String fieldName, int minLength, int maxLength) {
        if (value == null) {
            throw new InvalidRequestException(fieldName, fieldName + " must not be null");
        }
        String trimmed = value.trim();
        if (trimmed.isEmpty()) {
            throw new InvalidRequestException(fieldName, fieldName + " must not be blank");
        }
        if (trimmed.length() < minLength || trimmed.length() > maxLength) {
            throw new InvalidRequestException(
                    fieldName,
                    fieldName + " must be between " + minLength + " and " + maxLength + " characters after trimming"
            );
        }
        return trimmed;
    }

    private Set<String> normalizeTags(List<String> rawTags) {
        if (rawTags == null) {
            throw new InvalidRequestException("tags", "tags must not be null");
        }
        if (rawTags.size() > TAGS_MAX_COUNT) {
            throw new InvalidRequestException("tags", "tags must contain at most " + TAGS_MAX_COUNT + " items");
        }

        Set<String> normalized = new LinkedHashSet<>();
        Set<String> seenLower = new HashSet<>();
        for (int i = 0; i < rawTags.size(); i++) {
            String tag = rawTags.get(i);
            String fieldKey = "tags[" + i + "]";
            if (tag == null) {
                throw new InvalidRequestException(fieldKey, "tags must not contain null values");
            }
            String trimmed = tag.trim();
            if (trimmed.isEmpty()) {
                throw new InvalidRequestException(fieldKey, "tags must not contain blank values");
            }
            if (trimmed.length() < TAG_MIN || trimmed.length() > TAG_MAX) {
                throw new InvalidRequestException(
                        fieldKey,
                        "each tag must be between " + TAG_MIN + " and " + TAG_MAX + " characters after trimming"
                );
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

    private RepairRequestPageResponse toPageResponse(Page<RepairRequest> resultPage) {
        List<RepairRequestResponse> content = resultPage.getContent()
                .stream()
                .map(this::toResponse)
                .toList();
        boolean empty = resultPage.getTotalElements() == 0;
        return new RepairRequestPageResponse(
                content,
                resultPage.getNumber(),
                resultPage.getSize(),
                resultPage.getTotalElements(),
                empty ? 0 : resultPage.getTotalPages(),
                empty || resultPage.isFirst(),
                empty || resultPage.isLast()
        );
    }
}
