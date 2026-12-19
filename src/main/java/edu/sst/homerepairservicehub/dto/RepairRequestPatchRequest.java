package edu.sst.homerepairservicehub.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * Partial update payload for RepairRequest.
 * Omitted JSON fields leave existing values unchanged.
 * Explicitly supplied null values are detected via setter flags and rejected with 400 Bad Request.
 */
public class RepairRequestPatchRequest {

    @Size(max = 200, message = "title must be at most 200 characters")
    private String title;
    private boolean titleProvided;

    @Size(max = 2000, message = "description must be at most 2000 characters")
    private String description;
    private boolean descriptionProvided;

    private List<String> tags;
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
