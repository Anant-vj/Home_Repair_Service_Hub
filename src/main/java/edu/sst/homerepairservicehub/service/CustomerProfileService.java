package edu.sst.homerepairservicehub.service;

import edu.sst.homerepairservicehub.dto.CustomerProfileCreateRequest;
import edu.sst.homerepairservicehub.dto.CustomerProfilePatchRequest;
import edu.sst.homerepairservicehub.dto.CustomerProfileReplaceRequest;
import edu.sst.homerepairservicehub.dto.CustomerProfileResponse;
import edu.sst.homerepairservicehub.entity.CustomerProfile;
import edu.sst.homerepairservicehub.repository.CustomerProfileRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
public class CustomerProfileService {

    private final CustomerProfileRepository customerProfileRepository;

    public CustomerProfileService(CustomerProfileRepository customerProfileRepository) {
        this.customerProfileRepository = customerProfileRepository;
    }

    @Transactional
    public CustomerProfileResponse create(CustomerProfileCreateRequest request) {
        String name = normalizeRequiredText(request.name(), "name", 150);
        String email = normalizeEmail(request.email());
        String description = normalizeRequiredText(request.description(), "description", 1000);
        Set<String> tags = normalizeTags(request.tags());

        ensureEmailAvailable(email, null);

        CustomerProfile profile = new CustomerProfile(name, email, description, tags);
        CustomerProfile saved = saveProfile(profile);
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<CustomerProfileResponse> findAll() {
        return customerProfileRepository.findAll(Sort.by(Sort.Direction.ASC, "id"))
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public CustomerProfileResponse findById(Long id) {
        CustomerProfile profile = getProfileOrThrow(id);
        return toResponse(profile);
    }

    @Transactional
    public CustomerProfileResponse replace(Long id, CustomerProfileReplaceRequest request) {
        CustomerProfile profile = getProfileOrThrow(id);

        String name = normalizeRequiredText(request.name(), "name", 150);
        String email = normalizeEmail(request.email());
        String description = normalizeRequiredText(request.description(), "description", 1000);
        Set<String> tags = normalizeTags(request.tags());

        ensureEmailAvailable(email, id);

        profile.setName(name);
        profile.setEmail(email);
        profile.setDescription(description);
        profile.setTags(tags);

        CustomerProfile saved = saveProfile(profile);
        return toResponse(saved);
    }

    @Transactional
    public CustomerProfileResponse patch(Long id, CustomerProfilePatchRequest request) {
        if (request == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Request body must not be null");
        }

        CustomerProfile profile = getProfileOrThrow(id);

        if (request.isNameProvided()) {
            profile.setName(normalizeRequiredText(request.getName(), "name", 150));
        }

        if (request.isEmailProvided()) {
            String email = normalizeEmail(request.getEmail());
            ensureEmailAvailable(email, id);
            profile.setEmail(email);
        }

        if (request.isDescriptionProvided()) {
            profile.setDescription(normalizeRequiredText(request.getDescription(), "description", 1000));
        }

        if (request.isTagsProvided()) {
            profile.setTags(normalizeTags(request.getTags()));
        }

        CustomerProfile saved = saveProfile(profile);
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<CustomerProfileResponse> searchByTag(String tag) {
        if (tag == null || tag.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "tag query parameter must not be blank");
        }
        return customerProfileRepository.findDistinctByTag(tag.trim())
                .stream()
                .map(this::toResponse)
                .toList();
    }

    private CustomerProfile getProfileOrThrow(Long id) {
        return customerProfileRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Customer profile not found: " + id
                ));
    }

    private void ensureEmailAvailable(String normalizedEmail, Long currentProfileId) {
        customerProfileRepository.findByEmailIgnoreCase(normalizedEmail)
                .filter(existing -> currentProfileId == null || !existing.getId().equals(currentProfileId))
                .ifPresent(existing -> {
                    throw new ResponseStatusException(
                            HttpStatus.CONFLICT,
                            "Contact email is already in use: " + normalizedEmail
                    );
                });
    }

    private CustomerProfile saveProfile(CustomerProfile profile) {
        try {
            return customerProfileRepository.saveAndFlush(profile);
        } catch (DataIntegrityViolationException ex) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Contact email is already in use: " + profile.getEmail(),
                    ex
            );
        }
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

    private String normalizeEmail(String value) {
        String trimmed = normalizeRequiredText(value, "email", 255);
        return trimmed.toLowerCase(Locale.ROOT);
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

    private CustomerProfileResponse toResponse(CustomerProfile profile) {
        return new CustomerProfileResponse(
                profile.getId(),
                profile.getName(),
                profile.getEmail(),
                profile.getDescription(),
                List.copyOf(profile.getTags())
        );
    }
}
