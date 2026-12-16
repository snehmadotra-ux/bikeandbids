package com.bikeandbids.vehiclehistory.client;

import com.bikeandbids.common.exception.BusinessRuleException;
import com.bikeandbids.common.util.TimeProvider;
import java.math.BigDecimal;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Dev/sandbox vehicle verification client generating deterministic MoRTH RC & eChallan fixtures.
 */
@Component
@ConditionalOnProperty(name = "app.verification.provider", havingValue = "mock", matchIfMissing = true)
public class MockVehicleDataClient implements RcVerificationClient, ChallanLookupClient {

    private final TimeProvider timeProvider;

    public MockVehicleDataClient(TimeProvider timeProvider) {
        this.timeProvider = timeProvider;
    }

    @Override
    public String buildAuthorizationUrl(String state, String callbackUri) {
        return callbackUri + "?code=mock-digilocker-code&state=" + state;
    }

    @Override
    public VerifiedRcSnapshot fetchRcByAuthCode(
            String code,
            Long listingId,
            String registrationState,
            String sellerName,
            String regHint
    ) {
        if (code == null || code.isBlank()) {
            throw new BusinessRuleException("DigiLocker authorization code is required");
        }
        String statePrefix = (registrationState == null || registrationState.isBlank())
                ? "MH"
                : registrationState.trim().toUpperCase(Locale.ROOT);
        String regNumber = (regHint != null && !regHint.isBlank())
                ? regHint.trim().toUpperCase(Locale.ROOT)
                : String.format("%s12BB%04d", statePrefix, 1000 + (listingId % 9000));
        String chassis = String.format("MD2A11CY8P%07d", 1000000 + listingId);
        String engine = String.format("JEXCPB%07d", 2000000 + listingId);

        return new VerifiedRcSnapshot(
                "MOCK_DIGILOCKER_MORTH",
                regNumber,
                chassis,
                engine,
                sellerName
        );
    }

    @Override
    public AggregatedVehicleCheck fetchVehicleChecks(String regNumber, Long listingId, boolean consentGranted) {
        if (!consentGranted) {
            throw new BusinessRuleException("Aggregator lookup requires explicit seller consent");
        }
        boolean hasPendingChallan = listingId % 2 == 0;
        List<ChallanSnapshot> challans = hasPendingChallan
                ? List.of(new ChallanSnapshot(
                        "MHCH-" + (880000 + listingId),
                        "Over-speeding detected on urban expressway camera",
                        new BigDecimal("1000.00"),
                        "PENDING",
                        timeProvider.now().minus(18, ChronoUnit.DAYS)
                ))
                : List.of();

        return new AggregatedVehicleCheck(
                false,
                null,
                false,
                true,
                true,
                challans
        );
    }
}
