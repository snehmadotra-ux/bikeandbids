package com.bikeandbids.vehiclehistory.dto;

import java.time.Instant;

public record StartVerificationResponse(
        Long listingId,
        String oauthState,
        String authorizationUrl,
        Instant consentedAt
) {
}
