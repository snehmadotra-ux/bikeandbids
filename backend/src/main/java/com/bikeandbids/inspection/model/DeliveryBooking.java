package com.bikeandbids.inspection.model;

import com.bikeandbids.auth.model.User;
import com.bikeandbids.common.model.BaseEntity;
import com.bikeandbids.listing.model.BikeListing;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "delivery_bookings")
public class DeliveryBooking extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "listing_id", nullable = false)
    private BikeListing listing;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "buyer_id", nullable = false)
    private User buyer;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "seller_id", nullable = false)
    private User seller;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "mechanic_id")
    private MechanicProfile mechanic;

    @Column(name = "agreed_price", nullable = false, precision = 12, scale = 2)
    private BigDecimal agreedPrice;

    @Column(name = "booking_fee", nullable = false, precision = 12, scale = 2)
    private BigDecimal bookingFee;

    @Column(name = "meetup_address", nullable = false, length = 255)
    private String meetupAddress;

    @Column(name = "scheduled_at", nullable = false)
    private Instant scheduledAt;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 32)
    private BookingStatus status;

    protected DeliveryBooking() {
    }

    public DeliveryBooking(
            BikeListing listing,
            User buyer,
            User seller,
            BigDecimal agreedPrice,
            BigDecimal bookingFee,
            String meetupAddress,
            Instant scheduledAt
    ) {
        this.listing = listing;
        this.buyer = buyer;
        this.seller = seller;
        this.agreedPrice = agreedPrice;
        this.bookingFee = bookingFee;
        this.meetupAddress = meetupAddress;
        this.scheduledAt = scheduledAt;
        this.status = BookingStatus.PRICE_AGREED;
    }

    public BikeListing getListing() {
        return listing;
    }

    public User getBuyer() {
        return buyer;
    }

    public User getSeller() {
        return seller;
    }

    public MechanicProfile getMechanic() {
        return mechanic;
    }

    public BigDecimal getAgreedPrice() {
        return agreedPrice;
    }

    public BigDecimal getBookingFee() {
        return bookingFee;
    }

    public String getMeetupAddress() {
        return meetupAddress;
    }

    public Instant getScheduledAt() {
        return scheduledAt;
    }

    public BookingStatus getStatus() {
        return status;
    }

    public void markFeePaid() {
        this.status = BookingStatus.BOOKING_FEE_PAID;
    }

    public void assignMechanic(MechanicProfile mechanic) {
        this.mechanic = mechanic;
        this.status = BookingStatus.MECHANIC_ASSIGNED;
    }

    public void transitionStatus(BookingStatus nextStatus) {
        this.status = nextStatus;
    }
}
