package com.bikeandbids.vehiclehistory.client;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public interface ChallanLookupClient {

    AggregatedVehicleCheck fetchVehicleChecks(String regNumber, Long listingId, boolean consentGranted);

    record ChallanSnapshot(
            String challanNumber,
            String offenseSummary,
            BigDecimal fineAmount,
            String challanStatus,
            Instant issuedAt
    ) {
    }

    record AggregatedVehicleCheck(
            boolean hypothecated,
            String financerName,
            boolean blacklisted,
            boolean insuranceActive,
            boolean pucActive,
            List<ChallanSnapshot> challans
    ) {
    }
}
