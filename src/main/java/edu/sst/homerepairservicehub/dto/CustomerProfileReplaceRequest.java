package edu.sst.homerepairservicehub.dto;

import edu.sst.homerepairservicehub.validation.TrimmedSize;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record CustomerProfileReplaceRequest(
        @NotBlank(message = "name must not be blank")
        @TrimmedSize(min = 2, max = 100, message = "name must be between 2 and 100 characters after trimming")
        String name,

        @NotBlank(message = "email must not be blank")
        @Email(message = "email must be a valid email address")
        @Size(max = 254, message = "email must be at most 254 characters")
        String email,

        @NotBlank(message = "description must not be blank")
        @TrimmedSize(min = 5, max = 1000, message = "description must be between 5 and 1000 characters after trimming")
        String description,

        @NotNull(message = "tags must not be null")
        @Size(max = 10, message = "tags must contain at most 10 items")
        List<@NotBlank(message = "tags must not contain blank values")
                @TrimmedSize(min = 1, max = 40, message = "each tag must be between 1 and 40 characters after trimming") String> tags
) {
}
