package com.bikeandbids.inspection.dto;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;

public record CreateBookingRequest(
        @NotNull(message = "Listing ID is required")
        Long listingId,

        @NotBlank(message = "Meetup address is required")
        @Size(max = 255)
        String meetupAddress,

        @NotNull(message = "Scheduled inspection timestamp (UTC) is required")
        @Future(message = "Scheduled meetup timestamp must be in the future")
        Instant scheduledAt
) {
}
