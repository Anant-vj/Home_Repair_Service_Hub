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
import org.springframework.dao.DataIntegrityViolationException;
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
public class CustomerProfileService {

    private static final int NAME_MIN = 2;
    private static final int NAME_MAX = 100;
    private static final int EMAIL_MAX = 254;
    private static final int DESCRIPTION_MIN = 5;
    private static final int DESCRIPTION_MAX = 1000;
    private static final int TAGS_MAX_COUNT = 10;
    private static final int TAG_MIN = 1;
    private static final int TAG_MAX = 40;
    private static final int PAGE_SIZE_MIN = 1;
    private static final int PAGE_SIZE_MAX = 100;

    private final CustomerProfileRepository customerProfileRepository;

    public CustomerProfileService(CustomerProfileRepository customerProfileRepository) {
        this.customerProfileRepository = customerProfileRepository;
    }

    @Transactional
    public CustomerProfileResponse create(CustomerProfileCreateRequest request) {
        if (request == null) {
            throw new InvalidRequestException("Request body must not be null");
        }
        String name = normalizeRequiredText(request.name(), "name", NAME_MIN, NAME_MAX);
        String email = normalizeEmail(request.email());
        String description = normalizeRequiredText(request.description(), "description", DESCRIPTION_MIN, DESCRIPTION_MAX);
        Set<String> tags = normalizeTags(request.tags());

        ensureEmailAvailable(email, null);

        CustomerProfile profile = new CustomerProfile(name, email, description, tags);
        CustomerProfile saved = saveProfile(profile);
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public CustomerProfilePageResponse findAll(int page, int size) {
        Pageable pageable = createPageable(page, size);
        return toPageResponse(customerProfileRepository.findAll(pageable));
    }

    @Transactional(readOnly = true)
    public CustomerProfileResponse findById(Long id) {
        validatePositiveId(id, "id");
        return toResponse(getProfileOrThrow(id));
    }

    @Transactional
    public CustomerProfileResponse replace(Long id, CustomerProfileReplaceRequest request) {
        validatePositiveId(id, "id");
        if (request == null) {
            throw new InvalidRequestException("Request body must not be null");
        }
        CustomerProfile profile = getProfileOrThrow(id);

        String name = normalizeRequiredText(request.name(), "name", NAME_MIN, NAME_MAX);
        String email = normalizeEmail(request.email());
        String description = normalizeRequiredText(request.description(), "description", DESCRIPTION_MIN, DESCRIPTION_MAX);
        Set<String> tags = normalizeTags(request.tags());

        ensureEmailAvailable(email, id);

        profile.setName(name);
        profile.setEmail(email);
        profile.setDescription(description);
        profile.setTags(tags);

        return toResponse(saveProfile(profile));
    }

    @Transactional
    public CustomerProfileResponse patch(Long id, CustomerProfilePatchRequest request) {
        validatePositiveId(id, "id");
        if (request == null) {
            throw new InvalidRequestException("Request body must not be null");
        }

        CustomerProfile profile = getProfileOrThrow(id);

        if (request.isNameProvided()) {
            profile.setName(normalizeRequiredText(request.getName(), "name", NAME_MIN, NAME_MAX));
        }

        if (request.isEmailProvided()) {
            String email = normalizeEmail(request.getEmail());
            ensureEmailAvailable(email, id);
            profile.setEmail(email);
        }

        if (request.isDescriptionProvided()) {
            profile.setDescription(
                    normalizeRequiredText(request.getDescription(), "description", DESCRIPTION_MIN, DESCRIPTION_MAX)
            );
        }

        if (request.isTagsProvided()) {
            profile.setTags(normalizeTags(request.getTags()));
        }

        return toResponse(saveProfile(profile));
    }

    @Transactional(readOnly = true)
    public CustomerProfilePageResponse searchByTag(String tag, int page, int size) {
        String normalizedTag = normalizeRequiredText(tag, "tag", TAG_MIN, TAG_MAX);
        Pageable pageable = createPageable(page, size);
        return toPageResponse(customerProfileRepository.findDistinctByTag(normalizedTag, pageable));
    }

    private CustomerProfile getProfileOrThrow(Long id) {
        return customerProfileRepository.findById(id)
                .orElseThrow(() -> new CustomerProfileNotFoundException(id));
    }

    private void ensureEmailAvailable(String normalizedEmail, Long currentProfileId) {
        customerProfileRepository.findByEmailIgnoreCase(normalizedEmail)
                .filter(existing -> currentProfileId == null || !existing.getId().equals(currentProfileId))
                .ifPresent(existing -> {
                    throw new DuplicateCustomerProfileEmailException(normalizedEmail);
                });
    }

    private CustomerProfile saveProfile(CustomerProfile profile) {
        try {
            return customerProfileRepository.saveAndFlush(profile);
        } catch (DataIntegrityViolationException ex) {
            throw new DuplicateCustomerProfileEmailException(profile.getEmail(), ex);
        }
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

    private String normalizeEmail(String value) {
        if (value == null) {
            throw new InvalidRequestException("email", "email must not be null");
        }
        if (value.isBlank()) {
            throw new InvalidRequestException("email", "email must not be blank");
        }
        if (value.length() > EMAIL_MAX) {
            throw new InvalidRequestException("email", "email must be at most " + EMAIL_MAX + " characters");
        }
        if (!value.equals(value.trim())) {
            throw new InvalidRequestException("email", "email must be a valid email address");
        }
        return value.toLowerCase(Locale.ROOT);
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

    private CustomerProfileResponse toResponse(CustomerProfile profile) {
        return new CustomerProfileResponse(
                profile.getId(),
                profile.getName(),
                profile.getEmail(),
                profile.getDescription(),
                List.copyOf(profile.getTags())
        );
    }

    private CustomerProfilePageResponse toPageResponse(Page<CustomerProfile> resultPage) {
        List<CustomerProfileResponse> content = resultPage.getContent()
                .stream()
                .map(this::toResponse)
                .toList();
        boolean empty = resultPage.getTotalElements() == 0;
        return new CustomerProfilePageResponse(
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
