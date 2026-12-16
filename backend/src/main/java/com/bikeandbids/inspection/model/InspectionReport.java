package com.bikeandbids.inspection.model;

import com.bikeandbids.common.model.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "inspection_reports")
public class InspectionReport extends BaseEntity {

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "booking_id", nullable = false, unique = true)
    private DeliveryBooking booking;

    @Column(name = "engine_score", nullable = false)
    private int engineScore;

    @Column(name = "frame_score", nullable = false)
    private int frameScore;

    @Column(name = "electrical_score", nullable = false)
    private int electricalScore;

    @Column(name = "rc_chassis_matched", nullable = false)
    private boolean rcChassisMatched;

    @Column(name = "odo_tamper_flag", nullable = false)
    private boolean odoTamperFlag;

    @Column(name = "pending_challans", nullable = false, precision = 12, scale = 2)
    private BigDecimal pendingChallans;

    @Column(name = "repair_deduction", nullable = false, precision = 12, scale = 2)
    private BigDecimal repairDeduction;

    @Enumerated(EnumType.STRING)
    @Column(name = "verdict", nullable = false, length = 24)
    private InspectionVerdict verdict;

    @Column(name = "mechanic_notes", columnDefinition = "TEXT")
    private String mechanicNotes;

    @Column(name = "completed_at", nullable = false)
    private Instant completedAt;

    protected InspectionReport() {
    }

    public InspectionReport(
            DeliveryBooking booking,
            int engineScore,
            int frameScore,
            int electricalScore,
            boolean rcChassisMatched,
            boolean odoTamperFlag,
            BigDecimal pendingChallans,
            BigDecimal repairDeduction,
            InspectionVerdict verdict,
            String mechanicNotes,
            Instant completedAt
    ) {
        this.booking = booking;
        this.engineScore = engineScore;
        this.frameScore = frameScore;
        this.electricalScore = electricalScore;
        this.rcChassisMatched = rcChassisMatched;
        this.odoTamperFlag = odoTamperFlag;
        this.pendingChallans = pendingChallans;
        this.repairDeduction = repairDeduction;
        this.verdict = verdict;
        this.mechanicNotes = mechanicNotes;
        this.completedAt = completedAt;
    }

    public DeliveryBooking getBooking() {
        return booking;
    }

    public int getEngineScore() {
        return engineScore;
    }

    public int getFrameScore() {
        return frameScore;
    }

    public int getElectricalScore() {
        return electricalScore;
    }

    public boolean isRcChassisMatched() {
        return rcChassisMatched;
    }

    public boolean isOdoTamperFlag() {
        return odoTamperFlag;
    }

    public BigDecimal getPendingChallans() {
        return pendingChallans;
    }

    public BigDecimal getRepairDeduction() {
        return repairDeduction;
    }

    public InspectionVerdict getVerdict() {
        return verdict;
    }

    public String getMechanicNotes() {
        return mechanicNotes;
    }

    public Instant getCompletedAt() {
        return completedAt;
    }
}
