package com.bikeandbids.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record UpdateProfileRequest(
        @NotBlank(message = "Full name is required")
        @Size(max = 120)
        String fullName,

        @NotBlank(message = "Phone number is required")
        @Pattern(regexp = "^[0-9+\\-\\s]{10,20}$", message = "Phone number must be 10-20 valid characters")
        String phone,

        @NotBlank(message = "City is required")
        @Size(max = 80)
        String city
) {
}
