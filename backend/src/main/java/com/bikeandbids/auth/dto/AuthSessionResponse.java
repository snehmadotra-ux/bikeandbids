package com.bikeandbids.auth.dto;

public record AuthSessionResponse(
        boolean authenticated,
        UserProfileResponse user
) {
}
