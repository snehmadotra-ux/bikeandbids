package com.bikeandbids.auction.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.Instant;

public record CreateAuctionRequest(
        @NotNull(message = "Starting price is required")
        @DecimalMin(value = "1000.00", message = "Starting price must be at least 1000.00")
        BigDecimal startingPrice,

        @DecimalMin(value = "1000.00", message = "Reserve price must be at least 1000.00")
        BigDecimal reservePrice,

        @DecimalMin(value = "100.00", message = "Minimum bid increment must be at least 100.00")
        BigDecimal minIncrement,

        Instant startsAt,

        @NotNull(message = "Auction end timestamp (UTC) is required")
        Instant endsAt
) {
}
