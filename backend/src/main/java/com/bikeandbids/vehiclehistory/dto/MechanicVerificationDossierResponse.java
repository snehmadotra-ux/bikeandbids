package com.bikeandbids.vehiclehistory.dto;

import com.bikeandbids.vehiclehistory.model.ChallanRecord;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/**
 * Restricted vehicle history dossier decrypted exclusively for the assigned mechanic during active inspection.
 */
public record MechanicVerificationDossierResponse(
        Long bookingId,
        Long listingId,
        String regNumber,
        String chassisNumber,
        String engineNumber,
        String rcOwnerName,
        String financerName,
        boolean rcVerified,
        boolean hypothecated,
        boolean blacklisted,
        boolean insuranceActive,
        boolean pucActive,
        int pendingChallanCount,
        BigDecimal pendingChallanTotal,
        String sourceType,
        Instant fetchedAt,
        List<ChallanDto> challans
) {
    public record ChallanDto(
            String challanNumber,
            String offenseSummary,
            BigDecimal fineAmount,
            String challanStatus,
            Instant issuedAt
    ) {
        public static ChallanDto from(ChallanRecord challan) {
            return new ChallanDto(
                    challan.getChallanNumber(),
                    challan.getOffenseSummary(),
                    challan.getFineAmount(),
                    challan.getChallanStatus(),
                    challan.getIssuedAt()
            );
        }
    }
}
