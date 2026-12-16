package com.bikeandbids.vehiclehistory.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "app.verification.provider", havingValue = "live")
public class DigiLockerApiSetuClient implements RcVerificationClient {

    private final String clientId;
    private final String clientSecret;

    public DigiLockerApiSetuClient(
            @Value("${app.verification.api-setu-client-id:}") String clientId,
            @Value("${app.verification.api-setu-client-secret:}") String clientSecret
    ) {
        this.clientId = clientId;
        this.clientSecret = clientSecret;
    }

    @Override
    public String buildAuthorizationUrl(String state, String callbackUri) {
        assertConfigured();
        return "https://digilocker.meripehchaan.gov.in/public/oauth2/1/authorize?response_type=code&client_id="
                + clientId + "&redirect_uri=" + callbackUri + "&state=" + state;
    }

    @Override
    public VerifiedRcSnapshot fetchRcByAuthCode(
            String code,
            Long listingId,
            String registrationState,
            String sellerName,
            String regHint
    ) {
        assertConfigured();
        throw new IllegalStateException("Live API Setu / DigiLocker token exchange requires registered Requester endpoint credentials");
    }

    private void assertConfigured() {
        if (clientId.isBlank() || clientSecret.isBlank()) {
            throw new IllegalStateException("API Setu client credentials are missing from Vault KV");
        }
    }
}
