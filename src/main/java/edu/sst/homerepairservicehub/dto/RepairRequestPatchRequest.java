package edu.sst.homerepairservicehub.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import edu.sst.homerepairservicehub.validation.TrimmedSize;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * Partial update payload for RepairRequest.
 * Omitted JSON fields leave existing values unchanged.
 * Explicitly supplied null values are detected via setter flags and rejected with 400 Bad Request.
 * Supplying an empty tags array ([]) clears all tags. An empty object ({}) is a valid no-op.
 */
public class RepairRequestPatchRequest {

    @TrimmedSize(min = 2, max = 100, message = "title must be between 2 and 100 characters after trimming")
    private String title;
    private boolean titleProvided;

    @TrimmedSize(min = 5, max = 1000, message = "description must be between 5 and 1000 characters after trimming")
    private String description;
    private boolean descriptionProvided;

    @Size(max = 10, message = "tags must contain at most 10 items")
    private List<@NotBlank(message = "tags must not contain blank values")
            @TrimmedSize(min = 1, max = 40, message = "each tag must be between 1 and 40 characters after trimming") String> tags;
    private boolean tagsProvided;

    @Positive(message = "ownerId must be a positive number")
    private Long ownerId;
    private boolean ownerIdProvided;

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
        this.titleProvided = true;
    }

    @JsonIgnore
    public boolean isTitleProvided() {
        return titleProvided;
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

    public Long getOwnerId() {
        return ownerId;
    }

    public void setOwnerId(Long ownerId) {
        this.ownerId = ownerId;
        this.ownerIdProvided = true;
    }

    @JsonIgnore
    public boolean isOwnerIdProvided() {
        return ownerIdProvided;
    }
}
