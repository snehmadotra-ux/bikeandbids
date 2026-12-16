package com.bikeandbids.offer.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record SubmitOfferRequest(
        @NotNull(message = "Offer amount is required")
        @DecimalMin(value = "1000.00", message = "Offer amount must be at least 1000.00")
        BigDecimal offerAmount,

        @Size(max = 500)
        String message,

        @Min(1) @Max(168)
        Integer expiresInHours
) {
}
