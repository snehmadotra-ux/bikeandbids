package com.bikeandbids.inspection.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record MechanicProfileRequest(
        @NotBlank(message = "Service city is required")
        @Size(max = 80)
        String serviceCity,

        @NotBlank(message = "Specialization is required")
        @Size(max = 160)
        String specialization,

        boolean available
) {
}
