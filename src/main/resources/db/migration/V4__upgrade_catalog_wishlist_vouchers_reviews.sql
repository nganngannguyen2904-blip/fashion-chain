-- =============================================================
-- V4: Danh mục nâng cao, nhiều ảnh sản phẩm, wishlist, voucher, review
-- =============================================================

ALTER TABLE categories ADD COLUMN description VARCHAR(500);

ALTER TABLE products ADD COLUMN original_price DECIMAL(12,0);
ALTER TABLE products ADD COLUMN material VARCHAR(200);
ALTER TABLE products ADD COLUMN size_guide_type VARCHAR(20) NOT NULL DEFAULT 'TOP';
ALTER TABLE products ADD COLUMN featured BOOLEAN NOT NULL DEFAULT FALSE;

CREATE TABLE product_images (
    id         BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    product_id BIGINT       NOT NULL,
    image_url  VARCHAR(500) NOT NULL,
    public_id  VARCHAR(255),
    color      VARCHAR(30),
    sort_order INT          NOT NULL DEFAULT 0,
    is_primary BOOLEAN      NOT NULL DEFAULT FALSE,
    CONSTRAINT fk_pimg_product FOREIGN KEY (product_id) REFERENCES products (id) ON DELETE CASCADE
);
CREATE INDEX idx_pimg_product ON product_images (product_id, sort_order);

CREATE TABLE wishlists (
    id         BIGINT      NOT NULL AUTO_INCREMENT PRIMARY KEY,
    user_id    BIGINT      NOT NULL,
    product_id BIGINT      NOT NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT uk_wishlist UNIQUE (user_id, product_id),
    CONSTRAINT fk_wishlist_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_wishlist_product FOREIGN KEY (product_id) REFERENCES products (id) ON DELETE CASCADE
);

CREATE TABLE vouchers (
    id               BIGINT        NOT NULL AUTO_INCREMENT PRIMARY KEY,
    code             VARCHAR(50)   NOT NULL UNIQUE,
    name             VARCHAR(150)  NOT NULL,
    description      VARCHAR(500),
    discount_type    VARCHAR(20)   NOT NULL,
    discount_value   DECIMAL(12,0) NOT NULL,
    min_order_amount DECIMAL(12,0) NOT NULL DEFAULT 0,
    max_discount     DECIMAL(12,0),
    start_at         DATETIME(6)   NOT NULL,
    end_at           DATETIME(6)   NOT NULL,
    max_uses         INT,
    used_count       INT           NOT NULL DEFAULT 0,
    per_user_limit   INT           NOT NULL DEFAULT 1,
    scope_type       VARCHAR(20)   NOT NULL DEFAULT 'ALL',
    scope_id         BIGINT,
    active           BOOLEAN       NOT NULL DEFAULT TRUE,
    created_at       DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT chk_voucher_type CHECK (discount_type IN ('PERCENT', 'FIXED')),
    CONSTRAINT chk_voucher_scope CHECK (scope_type IN ('ALL', 'CATEGORY', 'PRODUCT')),
    CONSTRAINT chk_voucher_val CHECK (discount_value > 0)
);

CREATE TABLE voucher_usages (
    id              BIGINT        NOT NULL AUTO_INCREMENT PRIMARY KEY,
    voucher_id      BIGINT        NOT NULL,
    user_id         BIGINT        NOT NULL,
    order_id        BIGINT,
    discount_amount DECIMAL(12,0) NOT NULL,
    used_at         DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT fk_vusage_voucher FOREIGN KEY (voucher_id) REFERENCES vouchers (id) ON DELETE CASCADE,
    CONSTRAINT fk_vusage_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_vusage_order FOREIGN KEY (order_id) REFERENCES orders (id) ON DELETE SET NULL
);
CREATE INDEX idx_vusage_voucher_user ON voucher_usages (voucher_id, user_id);

CREATE TABLE reviews (
    id              BIGINT        NOT NULL AUTO_INCREMENT PRIMARY KEY,
    product_id      BIGINT        NOT NULL,
    user_id         BIGINT        NOT NULL,
    order_id        BIGINT        NOT NULL,
    rating          INT           NOT NULL,
    comment         VARCHAR(2000),
    image_url       VARCHAR(500),
    image_public_id VARCHAR(255),
    status          VARCHAR(20)   NOT NULL DEFAULT 'APPROVED',
    admin_reply     VARCHAR(1000),
    replied_at      DATETIME(6),
    created_at      DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT uk_review_user_product_order UNIQUE (user_id, product_id, order_id),
    CONSTRAINT chk_review_rating CHECK (rating BETWEEN 1 AND 5),
    CONSTRAINT chk_review_status CHECK (status IN ('APPROVED', 'HIDDEN')),
    CONSTRAINT fk_review_product FOREIGN KEY (product_id) REFERENCES products (id) ON DELETE CASCADE,
    CONSTRAINT fk_review_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_review_order FOREIGN KEY (order_id) REFERENCES orders (id) ON DELETE CASCADE
);
CREATE INDEX idx_reviews_product ON reviews (product_id, status, created_at);
