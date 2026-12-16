package com.bikeandbids.vehiclehistory.model;

import com.bikeandbids.auth.model.User;
import com.bikeandbids.listing.model.BikeListing;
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
@Table(name = "consent_audit_logs")
public class ConsentAuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "listing_id", nullable = false)
    private BikeListing listing;

    @Column(name = "provider", nullable = false, length = 64)
    private String provider;

    @Column(name = "consent_purpose", nullable = false, length = 255)
    private String consentPurpose;

    @Column(name = "scope_granted", nullable = false, length = 128)
    private String scopeGranted;

    @Column(name = "oauth_state", length = 128)
    private String oauthState;

    @Column(name = "is_revoked", nullable = false)
    private boolean revoked;

    @Column(name = "consented_at", nullable = false)
    private Instant consentedAt;

    @Column(name = "revoked_at")
    private Instant revokedAt;

    protected ConsentAuditLog() {
    }

    public ConsentAuditLog(
            User user,
            BikeListing listing,
            String provider,
            String consentPurpose,
            String scopeGranted,
            String oauthState,
            Instant consentedAt
    ) {
        this.user = user;
        this.listing = listing;
        this.provider = provider;
        this.consentPurpose = consentPurpose;
        this.scopeGranted = scopeGranted;
        this.oauthState = oauthState;
        this.revoked = false;
        this.consentedAt = consentedAt;
    }

    public Long getId() {
        return id;
    }

    public User getUser() {
        return user;
    }

    public BikeListing getListing() {
        return listing;
    }

    public String getProvider() {
        return provider;
    }

    public String getConsentPurpose() {
        return consentPurpose;
    }

    public String getScopeGranted() {
        return scopeGranted;
    }

    public String getOauthState() {
        return oauthState;
    }

    public boolean isRevoked() {
        return revoked;
    }

    public Instant getConsentedAt() {
        return consentedAt;
    }

    public Instant getRevokedAt() {
        return revokedAt;
    }

    public void consumeOauthState() {
        this.oauthState = null;
    }

    public void revoke(Instant revokedAt) {
        this.revoked = true;
        this.revokedAt = revokedAt;
        this.oauthState = null;
    }
}
