CREATE TABLE vehicle_verification_records (
    id BIGINT NOT NULL AUTO_INCREMENT,
    listing_id BIGINT NOT NULL,
    source_type VARCHAR(40) NOT NULL,
    reg_number_enc VARCHAR(512) NOT NULL,
    chassis_number_enc VARCHAR(512) NOT NULL,
    engine_number_enc VARCHAR(512) NOT NULL,
    rc_owner_name_enc VARCHAR(512) NOT NULL,
    financer_name VARCHAR(160) NULL,
    rc_verified BOOLEAN NOT NULL DEFAULT FALSE,
    is_hypothecated BOOLEAN NOT NULL DEFAULT FALSE,
    is_blacklisted BOOLEAN NOT NULL DEFAULT FALSE,
    insurance_active BOOLEAN NOT NULL DEFAULT FALSE,
    puc_active BOOLEAN NOT NULL DEFAULT FALSE,
    pending_challan_count INT NOT NULL DEFAULT 0,
    pending_challan_total DECIMAL(12, 2) NOT NULL DEFAULT 0.00,
    fetched_at DATETIME(3) NOT NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    CONSTRAINT uk_verification_listing UNIQUE (listing_id),
    CONSTRAINT fk_verification_listing FOREIGN KEY (listing_id) REFERENCES bike_listings (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE challan_records (
    id BIGINT NOT NULL AUTO_INCREMENT,
    verification_id BIGINT NOT NULL,
    challan_number VARCHAR(64) NOT NULL,
    offense_summary VARCHAR(255) NOT NULL,
    fine_amount DECIMAL(12, 2) NOT NULL,
    challan_status VARCHAR(24) NOT NULL,
    issued_at DATETIME(3) NOT NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    CONSTRAINT fk_challan_verification FOREIGN KEY (verification_id) REFERENCES vehicle_verification_records (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE consent_audit_logs (
    id BIGINT NOT NULL AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    listing_id BIGINT NOT NULL,
    provider VARCHAR(64) NOT NULL,
    consent_purpose VARCHAR(255) NOT NULL,
    scope_granted VARCHAR(128) NOT NULL,
    oauth_state VARCHAR(128) NULL,
    is_revoked BOOLEAN NOT NULL DEFAULT FALSE,
    consented_at DATETIME(3) NOT NULL,
    revoked_at DATETIME(3) NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_consent_user FOREIGN KEY (user_id) REFERENCES users (id),
    CONSTRAINT fk_consent_listing FOREIGN KEY (listing_id) REFERENCES bike_listings (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_consent_user_listing ON consent_audit_logs (user_id, listing_id, consented_at);
