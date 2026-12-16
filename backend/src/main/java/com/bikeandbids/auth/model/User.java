package com.bikeandbids.auth.model;

import com.bikeandbids.common.model.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;

@Entity
@Table(name = "users")
public class User extends BaseEntity {

    @Column(name = "keycloak_sub", nullable = false, unique = true, length = 64)
    private String keycloakSub;

    @Column(name = "full_name", nullable = false, length = 120)
    private String fullName;

    @Column(name = "email", nullable = false, unique = true, length = 160)
    private String email;

    @Column(name = "phone", unique = true, length = 24)
    private String phone;

    @Enumerated(EnumType.STRING)
    @Column(name = "role", nullable = false, length = 24)
    private Role role;

    @Column(name = "city", nullable = false, length = 80)
    private String city;

    @Column(name = "is_verified", nullable = false)
    private boolean verified;

    protected User() {
    }

    public User(
            String keycloakSub,
            String fullName,
            String email,
            String phone,
            Role role,
            String city,
            boolean verified
    ) {
        this.keycloakSub = keycloakSub;
        this.fullName = fullName;
        this.email = email;
        this.phone = phone;
        this.role = role;
        this.city = city;
        this.verified = verified;
    }

    public String getKeycloakSub() {
        return keycloakSub;
    }

    public String getFullName() {
        return fullName;
    }

    public String getEmail() {
        return email;
    }

    public String getPhone() {
        return phone;
    }

    public Role getRole() {
        return role;
    }

    public String getCity() {
        return city;
    }

    public boolean isVerified() {
        return verified;
    }

    public void syncFromKeycloak(String fullName, String email, Role role, boolean verified) {
        this.fullName = fullName;
        this.email = email;
        this.role = role;
        this.verified = verified;
    }

    public void rebindKeycloakSub(String keycloakSub) {
        this.keycloakSub = keycloakSub;
    }

    public void updateProfile(String fullName, String phone, String city) {
        this.fullName = fullName;
        this.phone = phone;
        this.city = city;
    }
}
