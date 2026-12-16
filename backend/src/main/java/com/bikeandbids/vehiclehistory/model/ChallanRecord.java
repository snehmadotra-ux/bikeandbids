package com.bikeandbids.vehiclehistory.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "challan_records")
public class ChallanRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "verification_id", nullable = false)
    private VehicleVerificationRecord verification;

    @Column(name = "challan_number", nullable = false, length = 64)
    private String challanNumber;

    @Column(name = "offense_summary", nullable = false, length = 255)
    private String offenseSummary;

    @Column(name = "fine_amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal fineAmount;

    @Column(name = "challan_status", nullable = false, length = 24)
    private String challanStatus;

    @Column(name = "issued_at", nullable = false)
    private Instant issuedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected ChallanRecord() {
    }

    public ChallanRecord(
            VehicleVerificationRecord verification,
            String challanNumber,
            String offenseSummary,
            BigDecimal fineAmount,
            String challanStatus,
            Instant issuedAt,
            Instant createdAt
    ) {
        this.verification = verification;
        this.challanNumber = challanNumber;
        this.offenseSummary = offenseSummary;
        this.fineAmount = fineAmount;
        this.challanStatus = challanStatus;
        this.issuedAt = issuedAt;
        this.createdAt = createdAt;
    }

    public Long getId() {
        return id;
    }

    public VehicleVerificationRecord getVerification() {
        return verification;
    }

    public String getChallanNumber() {
        return challanNumber;
    }

    public String getOffenseSummary() {
        return offenseSummary;
    }

    public BigDecimal getFineAmount() {
        return fineAmount;
    }

    public String getChallanStatus() {
        return challanStatus;
    }

    public Instant getIssuedAt() {
        return issuedAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
