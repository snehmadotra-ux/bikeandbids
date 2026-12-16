package com.bikeandbids.vehiclehistory.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "app.verification.provider", havingValue = "live")
public class AggregatorChallanClient implements ChallanLookupClient {

    private final String apiKey;

    public AggregatorChallanClient(@Value("${app.verification.aggregator-api-key:}") String apiKey) {
        this.apiKey = apiKey;
    }

    @Override
    public AggregatedVehicleCheck fetchVehicleChecks(String regNumber, Long listingId, boolean consentGranted) {
        if (apiKey.isBlank()) {
            throw new IllegalStateException("B2B RegTech aggregator API key is missing from Vault KV");
        }
        throw new IllegalStateException("Live B2B eChallan aggregator HTTP adapter requires production endpoint URL");
    }
}
