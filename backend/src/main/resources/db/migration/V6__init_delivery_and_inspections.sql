CREATE TABLE delivery_bookings (
    id BIGINT NOT NULL AUTO_INCREMENT,
    listing_id BIGINT NOT NULL,
    buyer_id BIGINT NOT NULL,
    seller_id BIGINT NOT NULL,
    mechanic_id BIGINT NULL,
    agreed_price DECIMAL(12, 2) NOT NULL,
    booking_fee DECIMAL(12, 2) NOT NULL,
    meetup_address VARCHAR(255) NOT NULL,
    scheduled_at DATETIME(3) NOT NULL,
    status VARCHAR(32) NOT NULL DEFAULT 'PRICE_AGREED',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    CONSTRAINT fk_booking_listing FOREIGN KEY (listing_id) REFERENCES bike_listings (id),
    CONSTRAINT fk_booking_buyer FOREIGN KEY (buyer_id) REFERENCES users (id),
    CONSTRAINT fk_booking_seller FOREIGN KEY (seller_id) REFERENCES users (id),
    CONSTRAINT fk_booking_mechanic FOREIGN KEY (mechanic_id) REFERENCES mechanic_profiles (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_booking_mechanic_status ON delivery_bookings (mechanic_id, status);

CREATE TABLE booking_fee_payments (
    id BIGINT NOT NULL AUTO_INCREMENT,
    booking_id BIGINT NOT NULL,
    amount DECIMAL(12, 2) NOT NULL,
    gateway_ref VARCHAR(128) NOT NULL,
    status VARCHAR(24) NOT NULL,
    paid_at DATETIME(3) NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    CONSTRAINT uk_payment_booking UNIQUE (booking_id),
    CONSTRAINT fk_payment_booking FOREIGN KEY (booking_id) REFERENCES delivery_bookings (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE inspection_reports (
    id BIGINT NOT NULL AUTO_INCREMENT,
    booking_id BIGINT NOT NULL,
    engine_score INT NOT NULL,
    frame_score INT NOT NULL,
    electrical_score INT NOT NULL,
    rc_chassis_matched BOOLEAN NOT NULL,
    odo_tamper_flag BOOLEAN NOT NULL DEFAULT FALSE,
    pending_challans DECIMAL(12, 2) NOT NULL DEFAULT 0.00,
    repair_deduction DECIMAL(12, 2) NOT NULL DEFAULT 0.00,
    verdict VARCHAR(24) NOT NULL,
    mechanic_notes TEXT NULL,
    completed_at DATETIME(3) NOT NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    CONSTRAINT uk_report_booking UNIQUE (booking_id),
    CONSTRAINT fk_report_booking FOREIGN KEY (booking_id) REFERENCES delivery_bookings (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE inspection_items (
    id BIGINT NOT NULL AUTO_INCREMENT,
    report_id BIGINT NOT NULL,
    category VARCHAR(48) NOT NULL,
    item_name VARCHAR(120) NOT NULL,
    check_status VARCHAR(16) NOT NULL,
    repair_estimate DECIMAL(12, 2) NOT NULL DEFAULT 0.00,
    photo_url VARCHAR(512) NULL,
    notes VARCHAR(255) NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_item_report FOREIGN KEY (report_id) REFERENCES inspection_reports (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE verification_access_logs (
    id BIGINT NOT NULL AUTO_INCREMENT,
    verification_id BIGINT NOT NULL,
    booking_id BIGINT NOT NULL,
    mechanic_user_id BIGINT NOT NULL,
    access_purpose VARCHAR(255) NOT NULL,
    accessed_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    CONSTRAINT fk_access_verification FOREIGN KEY (verification_id) REFERENCES vehicle_verification_records (id) ON DELETE CASCADE,
    CONSTRAINT fk_access_booking FOREIGN KEY (booking_id) REFERENCES delivery_bookings (id) ON DELETE CASCADE,
    CONSTRAINT fk_access_mechanic FOREIGN KEY (mechanic_user_id) REFERENCES users (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_access_booking_mechanic ON verification_access_logs (booking_id, mechanic_user_id, accessed_at);
