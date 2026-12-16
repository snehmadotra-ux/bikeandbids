package com.bikeandbids.listing.model;

import com.bikeandbids.auth.model.User;
import com.bikeandbids.common.model.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;

@Entity
@Table(name = "bike_listings")
public class BikeListing extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "seller_id", nullable = false)
    private User seller;

    @Enumerated(EnumType.STRING)
    @Column(name = "sale_type", nullable = false, length = 24)
    private SaleType saleType;

    @Column(name = "brand", nullable = false, length = 64)
    private String brand;

    @Column(name = "model", nullable = false, length = 96)
    private String model;

    @Column(name = "variant", length = 96)
    private String variant;

    @Column(name = "model_year", nullable = false)
    private int modelYear;

    @Column(name = "displacement_cc", nullable = false)
    private int displacementCc;

    @Column(name = "odometer_km", nullable = false)
    private int odometerKm;

    @Column(name = "owner_count", nullable = false)
    private int ownerCount;

    @Column(name = "city", nullable = false, length = 80)
    private String city;

    @Column(name = "registration_state", nullable = false, length = 16)
    private String registrationState;

    @Column(name = "has_hypothecation", nullable = false)
    private boolean hasHypothecation;

    @Column(name = "declared_flaws", columnDefinition = "TEXT")
    private String declaredFlaws;

    @Column(name = "mods_summary", columnDefinition = "TEXT")
    private String modsSummary;

    @Column(name = "asking_price", nullable = false, precision = 12, scale = 2)
    private BigDecimal askingPrice;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 24)
    private ListingStatus status;

    protected BikeListing() {
    }

    public BikeListing(
            User seller,
            SaleType saleType,
            String brand,
            String model,
            String variant,
            int modelYear,
            int displacementCc,
            int odometerKm,
            int ownerCount,
            String city,
            String registrationState,
            boolean hasHypothecation,
            String declaredFlaws,
            String modsSummary,
            BigDecimal askingPrice,
            ListingStatus status
    ) {
        this.seller = seller;
        this.saleType = saleType;
        this.brand = brand;
        this.model = model;
        this.variant = variant;
        this.modelYear = modelYear;
        this.displacementCc = displacementCc;
        this.odometerKm = odometerKm;
        this.ownerCount = ownerCount;
        this.city = city;
        this.registrationState = registrationState;
        this.hasHypothecation = hasHypothecation;
        this.declaredFlaws = declaredFlaws;
        this.modsSummary = modsSummary;
        this.askingPrice = askingPrice;
        this.status = status;
    }

    public User getSeller() {
        return seller;
    }

    public SaleType getSaleType() {
        return saleType;
    }

    public String getBrand() {
        return brand;
    }

    public String getModel() {
        return model;
    }

    public String getVariant() {
        return variant;
    }

    public int getModelYear() {
        return modelYear;
    }

    public int getDisplacementCc() {
        return displacementCc;
    }

    public int getOdometerKm() {
        return odometerKm;
    }

    public int getOwnerCount() {
        return ownerCount;
    }

    public String getCity() {
        return city;
    }

    public String getRegistrationState() {
        return registrationState;
    }

    public boolean isHasHypothecation() {
        return hasHypothecation;
    }

    public String getDeclaredFlaws() {
        return declaredFlaws;
    }

    public String getModsSummary() {
        return modsSummary;
    }

    public BigDecimal getAskingPrice() {
        return askingPrice;
    }

    public ListingStatus getStatus() {
        return status;
    }

    public void updateDetails(
            String variant,
            int odometerKm,
            String city,
            boolean hasHypothecation,
            String declaredFlaws,
            String modsSummary,
            BigDecimal askingPrice
    ) {
        this.variant = variant;
        this.odometerKm = odometerKm;
        this.city = city;
        this.hasHypothecation = hasHypothecation;
        this.declaredFlaws = declaredFlaws;
        this.modsSummary = modsSummary;
        this.askingPrice = askingPrice;
    }

    public void syncHypothecation(boolean hypothecated) {
        this.hasHypothecation = hypothecated;
    }

    public void transitionStatus(ListingStatus status) {
        this.status = status;
    }
}
