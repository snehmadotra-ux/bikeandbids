package com.bikeandbids.vehiclehistory.service;

import com.bikeandbids.auth.model.Role;
import com.bikeandbids.auth.model.User;
import com.bikeandbids.common.exception.ForbiddenAccessException;
import com.bikeandbids.inspection.model.BookingStatus;
import com.bikeandbids.inspection.model.DeliveryBooking;
import java.util.EnumSet;
import java.util.Set;
import org.springframework.stereotype.Component;

/**
 * Enforces DPDPA strict isolation: raw RC/chassis/owner PII unlocks only for the assigned mechanic
 * while the delivery inspection booking is in an active handover window.
 */
@Component
public class MechanicDossierAccessGuard {

    private static final Set<BookingStatus> ACTIVE_INSPECTION_STATUSES = EnumSet.of(
            BookingStatus.MECHANIC_ASSIGNED,
            BookingStatus.INSPECTION_LIVE
    );

    public void assertCanAccessDossier(DeliveryBooking booking, User caller) {
        if (caller.getRole() != Role.MECHANIC) {
            throw new ForbiddenAccessException("Only mechanics may access vehicle verification dossiers");
        }
        if (booking.getMechanic() == null || !booking.getMechanic().getUser().getId().equals(caller.getId())) {
            throw new ForbiddenAccessException("You are not the mechanic assigned to this delivery booking");
        }
        if (!ACTIVE_INSPECTION_STATUSES.contains(booking.getStatus())) {
            throw new ForbiddenAccessException(
                    "Verification dossier is only accessible during active delivery inspection (current status: "
                            + booking.getStatus() + ")"
            );
        }
    }
}
