package com.bikeandbids.auction.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

public record PlaceBidRequest(
        @NotNull(message = "Bid amount is required")
        @DecimalMin(value = "1.00", message = "Bid amount must be positive")
        BigDecimal amount
) {
}
