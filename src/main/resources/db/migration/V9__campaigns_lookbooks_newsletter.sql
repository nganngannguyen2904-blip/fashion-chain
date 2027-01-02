-- V9: Quản lý chiến dịch quảng cáo (Campaign), Lookbook / Shop The Look và đăng ký Newsletter
-- Thiết kế tương thích MySQL 8 và H2 (MODE=MySQL), không ảnh hưởng bảng hiện có.

CREATE TABLE campaigns (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    title VARCHAR(200) NOT NULL,
    subtitle VARCHAR(255),
    description VARCHAR(1000),
    campaign_type VARCHAR(30) NOT NULL DEFAULT 'HERO_VIDEO',
    video_url VARCHAR(500),
    video_public_id VARCHAR(255),
    poster_url VARCHAR(500),
    poster_public_id VARCHAR(255),
    banner_url VARCHAR(500),
    banner_public_id VARCHAR(255),
    cta_label VARCHAR(80),
    cta_url VARCHAR(300),
    secondary_cta_label VARCHAR(80),
    secondary_cta_url VARCHAR(300),
    start_date DATETIME,
    end_date DATETIME,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    display_order INT NOT NULL DEFAULT 0,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_campaigns_active_type_order ON campaigns (active, campaign_type, display_order);

CREATE TABLE lookbooks (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    title VARCHAR(200) NOT NULL,
    slug VARCHAR(220) NOT NULL UNIQUE,
    season VARCHAR(80),
    subtitle VARCHAR(255),
    description VARCHAR(1500),
    cover_image_url VARCHAR(500),
    cover_image_public_id VARCHAR(255),
    gallery_images TEXT,
    start_date DATETIME,
    end_date DATETIME,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    display_order INT NOT NULL DEFAULT 0,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_lookbooks_active_order ON lookbooks (active, display_order);

CREATE TABLE lookbook_items (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    lookbook_id BIGINT NOT NULL,
    product_id BIGINT NOT NULL,
    styling_note VARCHAR(255),
    hotspot_x INT NOT NULL DEFAULT 50,
    hotspot_y INT NOT NULL DEFAULT 50,
    sort_order INT NOT NULL DEFAULT 0,
    CONSTRAINT fk_lookbook_item_lookbook FOREIGN KEY (lookbook_id) REFERENCES lookbooks(id) ON DELETE CASCADE,
    CONSTRAINT fk_lookbook_item_product FOREIGN KEY (product_id) REFERENCES products(id) ON DELETE CASCADE,
    CONSTRAINT uq_lookbook_product UNIQUE (lookbook_id, product_id)
);

CREATE TABLE newsletter_subscribers (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    email VARCHAR(160) NOT NULL UNIQUE,
    subscribed_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    active BOOLEAN NOT NULL DEFAULT TRUE
);
