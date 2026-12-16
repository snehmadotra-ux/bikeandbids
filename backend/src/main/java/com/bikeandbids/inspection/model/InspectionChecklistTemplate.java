package com.bikeandbids.inspection.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "inspection_checklist_templates")
public class InspectionChecklistTemplate {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "category", nullable = false, length = 48)
    private String category;

    @Column(name = "item_name", nullable = false, length = 120)
    private String itemName;

    @Column(name = "is_critical", nullable = false)
    private boolean critical;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder;

    protected InspectionChecklistTemplate() {
    }

    public Long getId() {
        return id;
    }

    public String getCategory() {
        return category;
    }

    public String getItemName() {
        return itemName;
    }

    public boolean isCritical() {
        return critical;
    }

    public int getSortOrder() {
        return sortOrder;
    }
}
