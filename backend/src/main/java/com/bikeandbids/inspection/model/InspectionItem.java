package com.bikeandbids.inspection.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;

@Entity
@Table(name = "inspection_items")
public class InspectionItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "report_id", nullable = false)
    private InspectionReport report;

    @Column(name = "category", nullable = false, length = 48)
    private String category;

    @Column(name = "item_name", nullable = false, length = 120)
    private String itemName;

    @Enumerated(EnumType.STRING)
    @Column(name = "check_status", nullable = false, length = 16)
    private CheckStatus checkStatus;

    @Column(name = "repair_estimate", nullable = false, precision = 12, scale = 2)
    private BigDecimal repairEstimate;

    @Column(name = "photo_url", length = 512)
    private String photoUrl;

    @Column(name = "notes", length = 255)
    private String notes;

    protected InspectionItem() {
    }

    public InspectionItem(
            InspectionReport report,
            String category,
            String itemName,
            CheckStatus checkStatus,
            BigDecimal repairEstimate,
            String photoUrl,
            String notes
    ) {
        this.report = report;
        this.category = category;
        this.itemName = itemName;
        this.checkStatus = checkStatus;
        this.repairEstimate = repairEstimate;
        this.photoUrl = photoUrl;
        this.notes = notes;
    }

    public Long getId() {
        return id;
    }

    public InspectionReport getReport() {
        return report;
    }

    public String getCategory() {
        return category;
    }

    public String getItemName() {
        return itemName;
    }

    public CheckStatus getCheckStatus() {
        return checkStatus;
    }

    public BigDecimal getRepairEstimate() {
        return repairEstimate;
    }

    public String getPhotoUrl() {
        return photoUrl;
    }

    public String getNotes() {
        return notes;
    }
}
