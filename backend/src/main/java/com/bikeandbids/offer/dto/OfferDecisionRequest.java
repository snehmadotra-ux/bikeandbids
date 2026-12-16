package com.bikeandbids.offer.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record OfferDecisionRequest(
        @NotNull(message = "Decision action is required")
        DecisionAction action,

        @DecimalMin(value = "1000.00", message = "Counter amount must be at least 1000.00")
        BigDecimal counterAmount,

        @Size(max = 500)
        String note
) {
    public enum DecisionAction {
        ACCEPT,
        REJECT,
        COUNTER
    }
}
