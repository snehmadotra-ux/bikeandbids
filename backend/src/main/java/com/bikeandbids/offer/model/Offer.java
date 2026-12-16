package com.bikeandbids.offer.model;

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
@Table(name = "offers")
public class Offer extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "listing_id", nullable = false)
    private BikeListing listing;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "buyer_id", nullable = false)
    private User buyer;

    @Column(name = "offer_amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal offerAmount;

    @Column(name = "message", length = 500)
    private String message;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 24)
    private OfferStatus status;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    protected Offer() {
    }

    public Offer(BikeListing listing, User buyer, BigDecimal offerAmount, String message, Instant expiresAt) {
        this.listing = listing;
        this.buyer = buyer;
        this.offerAmount = offerAmount;
        this.message = message;
        this.status = OfferStatus.PENDING;
        this.expiresAt = expiresAt;
    }

    public BikeListing getListing() {
        return listing;
    }

    public User getBuyer() {
        return buyer;
    }

    public BigDecimal getOfferAmount() {
        return offerAmount;
    }

    public String getMessage() {
        return message;
    }

    public OfferStatus getStatus() {
        return status;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public void updateDecision(OfferStatus status, BigDecimal updatedAmount, String note) {
        this.status = status;
        if (updatedAmount != null) {
            this.offerAmount = updatedAmount;
        }
        if (note != null && !note.isBlank()) {
            this.message = note;
        }
    }
}
