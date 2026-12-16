package com.bikeandbids.vehiclehistory.model;

import com.bikeandbids.auth.model.User;
import com.bikeandbids.inspection.model.DeliveryBooking;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "verification_access_logs")
public class VerificationAccessLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "verification_id", nullable = false)
    private VehicleVerificationRecord verification;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "booking_id", nullable = false)
    private DeliveryBooking booking;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "mechanic_user_id", nullable = false)
    private User mechanicUser;

    @Column(name = "access_purpose", nullable = false, length = 255)
    private String accessPurpose;

    @Column(name = "accessed_at", nullable = false)
    private Instant accessedAt;

    protected VerificationAccessLog() {
    }

    public VerificationAccessLog(
            VehicleVerificationRecord verification,
            DeliveryBooking booking,
            User mechanicUser,
            String accessPurpose,
            Instant accessedAt
    ) {
        this.verification = verification;
        this.booking = booking;
        this.mechanicUser = mechanicUser;
        this.accessPurpose = accessPurpose;
        this.accessedAt = accessedAt;
    }

    public Long getId() {
        return id;
    }

    public VehicleVerificationRecord getVerification() {
        return verification;
    }

    public DeliveryBooking getBooking() {
        return booking;
    }

    public User getMechanicUser() {
        return mechanicUser;
    }

    public String getAccessPurpose() {
        return accessPurpose;
    }

    public Instant getAccessedAt() {
        return accessedAt;
    }
}
