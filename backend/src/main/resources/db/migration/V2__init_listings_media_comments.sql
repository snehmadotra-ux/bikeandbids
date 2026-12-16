CREATE TABLE bike_listings (
    id BIGINT NOT NULL AUTO_INCREMENT,
    seller_id BIGINT NOT NULL,
    sale_type VARCHAR(24) NOT NULL,
    brand VARCHAR(64) NOT NULL,
    model VARCHAR(96) NOT NULL,
    variant VARCHAR(96) NULL,
    model_year INT NOT NULL,
    displacement_cc INT NOT NULL,
    odometer_km INT NOT NULL,
    owner_count INT NOT NULL DEFAULT 1,
    city VARCHAR(80) NOT NULL,
    registration_state VARCHAR(16) NOT NULL,
    has_hypothecation BOOLEAN NOT NULL DEFAULT FALSE,
    declared_flaws TEXT NULL,
    mods_summary TEXT NULL,
    asking_price DECIMAL(12, 2) NOT NULL,
    status VARCHAR(24) NOT NULL DEFAULT 'DRAFT',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    CONSTRAINT fk_listing_seller FOREIGN KEY (seller_id) REFERENCES users (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_listings_filter
    ON bike_listings (status, sale_type, city, brand, asking_price);

CREATE TABLE listing_media (
    id BIGINT NOT NULL AUTO_INCREMENT,
    listing_id BIGINT NOT NULL,
    media_type VARCHAR(32) NOT NULL,
    url VARCHAR(512) NOT NULL,
    sort_order INT NOT NULL DEFAULT 0,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    CONSTRAINT fk_media_listing FOREIGN KEY (listing_id) REFERENCES bike_listings (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_media_listing_sort ON listing_media (listing_id, sort_order);

CREATE TABLE listing_comments (
    id BIGINT NOT NULL AUTO_INCREMENT,
    listing_id BIGINT NOT NULL,
    author_id BIGINT NOT NULL,
    parent_id BIGINT NULL,
    body TEXT NOT NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    CONSTRAINT fk_comment_listing FOREIGN KEY (listing_id) REFERENCES bike_listings (id) ON DELETE CASCADE,
    CONSTRAINT fk_comment_author FOREIGN KEY (author_id) REFERENCES users (id),
    CONSTRAINT fk_comment_parent FOREIGN KEY (parent_id) REFERENCES listing_comments (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_comments_listing_created ON listing_comments (listing_id, created_at);
