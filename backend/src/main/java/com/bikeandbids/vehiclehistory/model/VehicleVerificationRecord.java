package com.bikeandbids.vehiclehistory.model;

import com.bikeandbids.common.model.BaseEntity;
import com.bikeandbids.listing.model.BikeListing;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "vehicle_verification_records")
public class VehicleVerificationRecord extends BaseEntity {

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "listing_id", nullable = false, unique = true)
    private BikeListing listing;

    @Column(name = "source_type", nullable = false, length = 40)
    private String sourceType;

    @Column(name = "reg_number_enc", nullable = false, length = 512)
    private String regNumberEnc;

    @Column(name = "chassis_number_enc", nullable = false, length = 512)
    private String chassisNumberEnc;

    @Column(name = "engine_number_enc", nullable = false, length = 512)
    private String engineNumberEnc;

    @Column(name = "rc_owner_name_enc", nullable = false, length = 512)
    private String rcOwnerNameEnc;

    @Column(name = "financer_name", length = 160)
    private String financerName;

    @Column(name = "rc_verified", nullable = false)
    private boolean rcVerified;

    @Column(name = "is_hypothecated", nullable = false)
    private boolean hypothecated;

    @Column(name = "is_blacklisted", nullable = false)
    private boolean blacklisted;

    @Column(name = "insurance_active", nullable = false)
    private boolean insuranceActive;

    @Column(name = "puc_active", nullable = false)
    private boolean pucActive;

    @Column(name = "pending_challan_count", nullable = false)
    private int pendingChallanCount;

    @Column(name = "pending_challan_total", nullable = false, precision = 12, scale = 2)
    private BigDecimal pendingChallanTotal;

    @Column(name = "fetched_at", nullable = false)
    private Instant fetchedAt;

    protected VehicleVerificationRecord() {
    }

    public VehicleVerificationRecord(
            BikeListing listing,
            String sourceType,
            String regNumberEnc,
            String chassisNumberEnc,
            String engineNumberEnc,
            String rcOwnerNameEnc,
            String financerName,
            boolean rcVerified,
            boolean hypothecated,
            boolean blacklisted,
            boolean insuranceActive,
            boolean pucActive,
            int pendingChallanCount,
            BigDecimal pendingChallanTotal,
            Instant fetchedAt
    ) {
        this.listing = listing;
        this.sourceType = sourceType;
        this.regNumberEnc = regNumberEnc;
        this.chassisNumberEnc = chassisNumberEnc;
        this.engineNumberEnc = engineNumberEnc;
        this.rcOwnerNameEnc = rcOwnerNameEnc;
        this.financerName = financerName;
        this.rcVerified = rcVerified;
        this.hypothecated = hypothecated;
        this.blacklisted = blacklisted;
        this.insuranceActive = insuranceActive;
        this.pucActive = pucActive;
        this.pendingChallanCount = pendingChallanCount;
        this.pendingChallanTotal = pendingChallanTotal;
        this.fetchedAt = fetchedAt;
    }

    public BikeListing getListing() {
        return listing;
    }

    public String getSourceType() {
        return sourceType;
    }

    public String getRegNumberEnc() {
        return regNumberEnc;
    }

    public String getChassisNumberEnc() {
        return chassisNumberEnc;
    }

    public String getEngineNumberEnc() {
        return engineNumberEnc;
    }

    public String getRcOwnerNameEnc() {
        return rcOwnerNameEnc;
    }

    public String getFinancerName() {
        return financerName;
    }

    public boolean isRcVerified() {
        return rcVerified;
    }

    public boolean isHypothecated() {
        return hypothecated;
    }

    public boolean isBlacklisted() {
        return blacklisted;
    }

    public boolean isInsuranceActive() {
        return insuranceActive;
    }

    public boolean isPucActive() {
        return pucActive;
    }

    public int getPendingChallanCount() {
        return pendingChallanCount;
    }

    public BigDecimal getPendingChallanTotal() {
        return pendingChallanTotal;
    }

    public Instant getFetchedAt() {
        return fetchedAt;
    }

    public void refreshSnapshot(
            String sourceType,
            String regNumberEnc,
            String chassisNumberEnc,
            String engineNumberEnc,
            String rcOwnerNameEnc,
            String financerName,
            boolean rcVerified,
            boolean hypothecated,
            boolean blacklisted,
            boolean insuranceActive,
            boolean pucActive,
            int pendingChallanCount,
            BigDecimal pendingChallanTotal,
            Instant fetchedAt
    ) {
        this.sourceType = sourceType;
        this.regNumberEnc = regNumberEnc;
        this.chassisNumberEnc = chassisNumberEnc;
        this.engineNumberEnc = engineNumberEnc;
        this.rcOwnerNameEnc = rcOwnerNameEnc;
        this.financerName = financerName;
        this.rcVerified = rcVerified;
        this.hypothecated = hypothecated;
        this.blacklisted = blacklisted;
        this.insuranceActive = insuranceActive;
        this.pucActive = pucActive;
        this.pendingChallanCount = pendingChallanCount;
        this.pendingChallanTotal = pendingChallanTotal;
        this.fetchedAt = fetchedAt;
    }
}
