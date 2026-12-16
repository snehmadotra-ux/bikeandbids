package com.bikeandbids.inspection.dto;

import com.bikeandbids.inspection.model.CheckStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.List;

public record SubmitInspectionRequest(
        @Min(0) @Max(100)
        int engineScore,

        @Min(0) @Max(100)
        int frameScore,

        @Min(0) @Max(100)
        int electricalScore,

        boolean rcChassisMatched,

        boolean odoTamperFlag,

        @DecimalMin(value = "0.00")
        BigDecimal pendingChallans,

        String mechanicNotes,

        @NotEmpty(message = "At least one inspection checklist item is required")
        @Valid
        List<ItemInput> items
) {
    public record ItemInput(
            @NotBlank @Size(max = 48)
            String category,

            @NotBlank @Size(max = 120)
            String itemName,

            @NotNull
            CheckStatus checkStatus,

            @DecimalMin(value = "0.00")
            BigDecimal repairEstimate,

            boolean critical,

            @Size(max = 512)
            String photoUrl,

            @Size(max = 255)
            String notes
    ) {
    }
}
