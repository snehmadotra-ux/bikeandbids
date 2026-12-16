package com.bikeandbids.auth.dto;

import com.bikeandbids.auth.model.Role;
import com.bikeandbids.auth.model.User;

public record UserProfileResponse(
        Long id,
        String keycloakSub,
        String fullName,
        String email,
        String phone,
        Role role,
        String city,
        boolean verified
) {
    public static UserProfileResponse from(User user) {
        return new UserProfileResponse(
                user.getId(),
                user.getKeycloakSub(),
                user.getFullName(),
                user.getEmail(),
                user.getPhone(),
                user.getRole(),
                user.getCity(),
                user.isVerified()
        );
    }
}
