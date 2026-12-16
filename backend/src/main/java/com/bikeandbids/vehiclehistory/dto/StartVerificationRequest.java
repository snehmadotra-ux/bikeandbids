package com.bikeandbids.vehiclehistory.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Size;

public record StartVerificationRequest(
        @AssertTrue(message = "Explicit seller consent is required before pulling RC or challan history")
        boolean consentGranted,

        @Size(max = 255)
        String consentPurpose
) {
}
