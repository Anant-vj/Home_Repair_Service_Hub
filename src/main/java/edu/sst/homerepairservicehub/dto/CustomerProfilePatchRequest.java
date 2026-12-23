package edu.sst.homerepairservicehub.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import edu.sst.homerepairservicehub.validation.TrimmedSize;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * Partial update payload for CustomerProfile.
 * Omitted JSON fields leave existing values unchanged.
 * Explicitly supplied null values are detected via setter flags and rejected with 400 Bad Request.
 * Supplying an empty tags array ([]) clears all tags. An empty object ({}) is a valid no-op.
 */
public class CustomerProfilePatchRequest {

    @TrimmedSize(min = 2, max = 100, message = "name must be between 2 and 100 characters after trimming")
    private String name;
    private boolean nameProvided;

    @Email(message = "email must be a valid email address")
    @Size(max = 254, message = "email must be at most 254 characters")
    private String email;
    private boolean emailProvided;

    @TrimmedSize(min = 5, max = 1000, message = "description must be between 5 and 1000 characters after trimming")
    private String description;
    private boolean descriptionProvided;

    @Size(max = 10, message = "tags must contain at most 10 items")
    private List<@NotBlank(message = "tags must not contain blank values")
            @TrimmedSize(min = 1, max = 40, message = "each tag must be between 1 and 40 characters after trimming") String> tags;
    private boolean tagsProvided;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
        this.nameProvided = true;
    }

    @JsonIgnore
    public boolean isNameProvided() {
        return nameProvided;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
        this.emailProvided = true;
    }

    @JsonIgnore
    public boolean isEmailProvided() {
        return emailProvided;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
        this.descriptionProvided = true;
    }

    @JsonIgnore
    public boolean isDescriptionProvided() {
        return descriptionProvided;
    }

    public List<String> getTags() {
        return tags;
    }

    public void setTags(List<String> tags) {
        this.tags = tags;
        this.tagsProvided = true;
    }

    @JsonIgnore
    public boolean isTagsProvided() {
        return tagsProvided;
    }
}
