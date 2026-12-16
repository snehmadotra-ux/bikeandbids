package com.bikeandbids.listing.dto;

import com.bikeandbids.listing.model.SaleType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record CreateListingRequest(
        @NotNull(message = "Sale type is required")
        SaleType saleType,

        @NotBlank(message = "Brand is required")
        @Size(max = 64)
        String brand,

        @NotBlank(message = "Model is required")
        @Size(max = 96)
        String model,

        @Size(max = 96)
        String variant,

        @Min(1970) @Max(2030)
        int modelYear,

        @Min(49) @Max(2500)
        int displacementCc,

        @Min(0) @Max(500000)
        int odometerKm,

        @Min(1) @Max(10)
        int ownerCount,

        @NotBlank(message = "City is required")
        @Size(max = 80)
        String city,

        @NotBlank(message = "Registration state code is required (e.g. MH, KA, DL)")
        @Size(max = 16)
        String registrationState,

        boolean hasHypothecation,

        String declaredFlaws,

        String modsSummary,

        @NotNull(message = "Asking or starting reference price is required")
        @DecimalMin(value = "1000.00", message = "Price must be at least 1000.00")
        BigDecimal askingPrice,

        boolean publishImmediately
) {
}
