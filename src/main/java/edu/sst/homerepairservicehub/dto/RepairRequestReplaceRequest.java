package edu.sst.homerepairservicehub.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.List;

public record RepairRequestReplaceRequest(
        @NotBlank(message = "title must not be blank")
        @Size(max = 200, message = "title must be at most 200 characters")
        String title,

        @NotBlank(message = "description must not be blank")
        @Size(max = 2000, message = "description must be at most 2000 characters")
        String description,

        @NotEmpty(message = "tags must contain at least one tag")
        List<@NotBlank(message = "tags must not contain blank values")
                @Size(max = 100, message = "each tag must be at most 100 characters") String> tags,

        @NotNull(message = "ownerId must not be null")
        @Positive(message = "ownerId must be a positive number")
        Long ownerId
) {
}
