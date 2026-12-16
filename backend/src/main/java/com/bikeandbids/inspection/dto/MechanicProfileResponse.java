package com.bikeandbids.inspection.dto;

import com.bikeandbids.inspection.model.MechanicProfile;
import java.math.BigDecimal;

public record MechanicProfileResponse(
        Long id,
        Long userId,
        String fullName,
        String serviceCity,
        String specialization,
        BigDecimal rating,
        int completedInspections,
        boolean available
) {
    public static MechanicProfileResponse from(MechanicProfile profile) {
        return new MechanicProfileResponse(
                profile.getId(),
                profile.getUser().getId(),
                profile.getUser().getFullName(),
                profile.getServiceCity(),
                profile.getSpecialization(),
                profile.getRating(),
                profile.getCompletedInspections(),
                profile.isAvailable()
        );
    }
}
