package com.bikeandbids.listing.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record UpdateListingRequest(
        @Size(max = 96)
        String variant,

        @Min(0) @Max(500000)
        int odometerKm,

        @NotBlank(message = "City is required")
        @Size(max = 80)
        String city,

        boolean hasHypothecation,

        String declaredFlaws,

        String modsSummary,

        @NotNull
        @DecimalMin(value = "1000.00")
        BigDecimal askingPrice
) {
}
