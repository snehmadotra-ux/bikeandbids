package com.bikeandbids.vehiclehistory.service;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.bikeandbids.auth.model.Role;
import com.bikeandbids.auth.model.User;
import com.bikeandbids.common.exception.ForbiddenAccessException;
import com.bikeandbids.inspection.model.BookingStatus;
import com.bikeandbids.inspection.model.DeliveryBooking;
import com.bikeandbids.inspection.model.MechanicProfile;
import com.bikeandbids.listing.model.BikeListing;
import com.bikeandbids.listing.model.ListingStatus;
import com.bikeandbids.listing.model.SaleType;
import java.math.BigDecimal;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class MechanicDossierAccessGuardTest {

    private final MechanicDossierAccessGuard guard = new MechanicDossierAccessGuard();

    @Test
    void allowsAssignedMechanicDuringActiveInspectionWindow() {
        User assignedMechanicUser = user(3L, Role.MECHANIC);
        DeliveryBooking booking = bookingWithStatus(assignedMechanicUser, BookingStatus.MECHANIC_ASSIGNED);

        assertThatCode(() -> guard.assertCanAccessDossier(booking, assignedMechanicUser))
                .doesNotThrowAnyException();

        booking.transitionStatus(BookingStatus.INSPECTION_LIVE);
        assertThatCode(() -> guard.assertCanAccessDossier(booking, assignedMechanicUser))
                .doesNotThrowAnyException();
    }

    @Test
    void blocksBuyersOtherMechanicsAndCompletedBookings() {
        User assignedMechanicUser = user(3L, Role.MECHANIC);
        User otherMechanicUser = user(4L, Role.MECHANIC);
        User buyerUser = user(1L, Role.BUYER);
        DeliveryBooking booking = bookingWithStatus(assignedMechanicUser, BookingStatus.MECHANIC_ASSIGNED);

        assertThatThrownBy(() -> guard.assertCanAccessDossier(booking, buyerUser))
                .isInstanceOf(ForbiddenAccessException.class);
        assertThatThrownBy(() -> guard.assertCanAccessDossier(booking, otherMechanicUser))
                .isInstanceOf(ForbiddenAccessException.class);

        booking.transitionStatus(BookingStatus.COMPLETED);
        assertThatThrownBy(() -> guard.assertCanAccessDossier(booking, assignedMechanicUser))
                .isInstanceOf(ForbiddenAccessException.class);
    }

    private User user(Long id, Role role) {
        User u = new User("sub-" + id, "User " + id, "u" + id + "@bike.in", null, role, "Pune", true);
        ReflectionTestUtils.setField(u, "id", id);
        return u;
    }

    private DeliveryBooking bookingWithStatus(User mechanicUser, BookingStatus status) {
        User buyer = user(1L, Role.BUYER);
        User seller = user(2L, Role.SELLER);
        BikeListing listing = new BikeListing(
                seller, SaleType.FIXED_PRICE, "Royal Enfield", "Classic 350", "Signals",
                2023, 349, 6100, 1, "Pune", "MH", false, null, null,
                new BigDecimal("185000.00"), ListingStatus.SOLD
        );
        DeliveryBooking booking = new DeliveryBooking(
                listing, buyer, seller, new BigDecimal("180000.00"),
                new BigDecimal("499.00"), "Kothrud Hub, Pune", Instant.now().plusSeconds(7200)
        );
        MechanicProfile profile = new MechanicProfile(mechanicUser, "Pune", "Royal Enfield");
        booking.assignMechanic(profile);
        booking.transitionStatus(status);
        return booking;
    }
}
