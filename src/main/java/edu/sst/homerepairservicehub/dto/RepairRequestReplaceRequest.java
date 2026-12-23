package edu.sst.homerepairservicehub.dto;

import edu.sst.homerepairservicehub.validation.TrimmedSize;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.List;

public record RepairRequestReplaceRequest(
        @NotBlank(message = "title must not be blank")
        @TrimmedSize(min = 2, max = 100, message = "title must be between 2 and 100 characters after trimming")
        String title,

        @NotBlank(message = "description must not be blank")
        @TrimmedSize(min = 5, max = 1000, message = "description must be between 5 and 1000 characters after trimming")
        String description,

        @NotNull(message = "tags must not be null")
        @Size(max = 10, message = "tags must contain at most 10 items")
        List<@NotBlank(message = "tags must not contain blank values")
                @TrimmedSize(min = 1, max = 40, message = "each tag must be between 1 and 40 characters after trimming") String> tags,

        @NotNull(message = "ownerId must not be null")
        @Positive(message = "ownerId must be a positive number")
        Long ownerId
) {
}
