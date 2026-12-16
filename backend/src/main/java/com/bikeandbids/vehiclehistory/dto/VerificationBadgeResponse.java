package com.bikeandbids.vehiclehistory.dto;

import com.bikeandbids.vehiclehistory.model.VehicleVerificationRecord;
import java.math.BigDecimal;
import java.time.Instant;

/**
 * Non-PII derived trust badges exposed publicly on listings; never includes RC/chassis/engine/owner PII.
 */
public record VerificationBadgeResponse(
        Long listingId,
        boolean rcVerified,
        boolean hypothecated,
        String financerName,
        boolean blacklisted,
        boolean insuranceActive,
        boolean pucActive,
        int pendingChallanCount,
        BigDecimal pendingChallanTotal,
        String sourceType,
        Instant fetchedAt
) {
    public static VerificationBadgeResponse unverified(Long listingId) {
        return new VerificationBadgeResponse(
                listingId,
                false,
                false,
                null,
                false,
                false,
                false,
                0,
                BigDecimal.ZERO,
                null,
                null
        );
    }

    public static VerificationBadgeResponse from(VehicleVerificationRecord record) {
        return new VerificationBadgeResponse(
                record.getListing().getId(),
                record.isRcVerified(),
                record.isHypothecated(),
                record.getFinancerName(),
                record.isBlacklisted(),
                record.isInsuranceActive(),
                record.isPucActive(),
                record.getPendingChallanCount(),
                record.getPendingChallanTotal(),
                record.getSourceType(),
                record.getFetchedAt()
        );
    }
}
