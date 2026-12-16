package com.bikeandbids.vehiclehistory.client;

public interface RcVerificationClient {

    String buildAuthorizationUrl(String state, String callbackUri);

    VerifiedRcSnapshot fetchRcByAuthCode(String code, Long listingId, String registrationState, String sellerName, String regHint);

    record VerifiedRcSnapshot(
            String sourceType,
            String regNumber,
            String chassisNumber,
            String engineNumber,
            String rcOwnerName
    ) {
    }
}
