package com.bikeandbids.inspection.model;

import com.bikeandbids.auth.model.User;
import com.bikeandbids.common.model.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;

@Entity
@Table(name = "mechanic_profiles")
public class MechanicProfile extends BaseEntity {

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    @Column(name = "service_city", nullable = false, length = 80)
    private String serviceCity;

    @Column(name = "specialization", nullable = false, length = 160)
    private String specialization;

    @Column(name = "rating", nullable = false, precision = 3, scale = 2)
    private BigDecimal rating;

    @Column(name = "completed_inspections", nullable = false)
    private int completedInspections;

    @Column(name = "is_available", nullable = false)
    private boolean available;

    protected MechanicProfile() {
    }

    public MechanicProfile(User user, String serviceCity, String specialization) {
        this.user = user;
        this.serviceCity = serviceCity;
        this.specialization = specialization;
        this.rating = new BigDecimal("5.00");
        this.completedInspections = 0;
        this.available = true;
    }

    public User getUser() {
        return user;
    }

    public String getServiceCity() {
        return serviceCity;
    }

    public String getSpecialization() {
        return specialization;
    }

    public BigDecimal getRating() {
        return rating;
    }

    public int getCompletedInspections() {
        return completedInspections;
    }

    public boolean isAvailable() {
        return available;
    }

    public void updateProfile(String serviceCity, String specialization, boolean available) {
        this.serviceCity = serviceCity;
        this.specialization = specialization;
        this.available = available;
    }

    public void incrementCompletedInspections() {
        this.completedInspections++;
    }
}
