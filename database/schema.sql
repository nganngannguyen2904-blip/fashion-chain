-- =============================================================
-- Fashion Chain - Schema MySQL 8.0 đầy đủ (đồng bộ Flyway V1 - V6)
-- Lưu ý: Production/nâng cấp nên dùng Flyway (db/migration), KHÔNG chạy DROP TABLE trên DB có dữ liệu.
-- =============================================================
CREATE DATABASE IF NOT EXISTS fashion_chain
    CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE fashion_chain;

SET FOREIGN_KEY_CHECKS = 0;
DROP TABLE IF EXISTS return_items, return_requests, payments, order_status_history,
    reviews, voucher_usages, vouchers, wishlists, product_images, product_colors,
    stock_transfer_items, stock_transfers, inventory_transactions,
    password_reset_tokens, user_addresses,
    chat_messages, notifications, order_items, orders, cart_items,
    branch_inventory, product_variants, products, categories, refresh_tokens, users, store_branches;
SET FOREIGN_KEY_CHECKS = 1;
-- =============================================================
-- V1: Baseline schema Fashion Chain (tương thích MySQL 8.0 & H2 MySQL mode)
-- =============================================================

CREATE TABLE IF NOT EXISTS store_branches (
    id         BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    name       VARCHAR(100) NOT NULL,
    address    VARCHAR(255) NOT NULL,
    phone      VARCHAR(20),
    active     BOOLEAN      NOT NULL DEFAULT TRUE
);

CREATE TABLE IF NOT EXISTS users (
    id               BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    email            VARCHAR(100) NOT NULL UNIQUE,
    password_hash    VARCHAR(100) NOT NULL,
    full_name        VARCHAR(100) NOT NULL,
    phone            VARCHAR(20),
    avatar_url       VARCHAR(500),
    avatar_public_id VARCHAR(255),
    role             VARCHAR(20)  NOT NULL,
    branch_id        BIGINT,
    enabled          BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at       DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT chk_users_role CHECK (role IN ('ADMIN', 'BRANCH_MANAGER', 'STAFF', 'CUSTOMER')),
    CONSTRAINT fk_users_branch FOREIGN KEY (branch_id) REFERENCES store_branches (id)
);

CREATE TABLE IF NOT EXISTS refresh_tokens (
    id         BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    token      VARCHAR(100) NOT NULL UNIQUE,
    user_id    BIGINT       NOT NULL,
    expires_at DATETIME(6)  NOT NULL,
    revoked    BOOLEAN      NOT NULL DEFAULT FALSE,
    CONSTRAINT fk_refresh_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS categories (
    id   BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    slug VARCHAR(120) NOT NULL UNIQUE
);

CREATE TABLE IF NOT EXISTS products (
    id              BIGINT        NOT NULL AUTO_INCREMENT PRIMARY KEY,
    category_id     BIGINT        NOT NULL,
    name            VARCHAR(200)  NOT NULL,
    slug            VARCHAR(220)  NOT NULL UNIQUE,
    description     VARCHAR(2000),
    price           DECIMAL(12,0) NOT NULL,
    image_url       VARCHAR(500),
    image_public_id VARCHAR(255),
    active          BOOLEAN       NOT NULL DEFAULT TRUE,
    created_at      DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT chk_products_price CHECK (price >= 0),
    CONSTRAINT fk_products_category FOREIGN KEY (category_id) REFERENCES categories (id)
);

CREATE TABLE IF NOT EXISTS product_variants (
    id         BIGINT      NOT NULL AUTO_INCREMENT PRIMARY KEY,
    product_id BIGINT      NOT NULL,
    sku        VARCHAR(50) NOT NULL UNIQUE,
    color      VARCHAR(30) NOT NULL,
    size       VARCHAR(10) NOT NULL,
    CONSTRAINT uk_variant UNIQUE (product_id, color, size),
    CONSTRAINT fk_variants_product FOREIGN KEY (product_id) REFERENCES products (id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS branch_inventory (
    id         BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    branch_id  BIGINT NOT NULL,
    variant_id BIGINT NOT NULL,
    quantity   INT    NOT NULL DEFAULT 0,
    CONSTRAINT uk_inventory UNIQUE (branch_id, variant_id),
    CONSTRAINT chk_inventory_qty CHECK (quantity >= 0),
    CONSTRAINT fk_inventory_branch FOREIGN KEY (branch_id) REFERENCES store_branches (id),
    CONSTRAINT fk_inventory_variant FOREIGN KEY (variant_id) REFERENCES product_variants (id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS cart_items (
    id         BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    user_id    BIGINT NOT NULL,
    variant_id BIGINT NOT NULL,
    branch_id  BIGINT NOT NULL,
    quantity   INT    NOT NULL,
    CONSTRAINT uk_cart UNIQUE (user_id, variant_id),
    CONSTRAINT chk_cart_qty CHECK (quantity > 0),
    CONSTRAINT fk_cart_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_cart_variant FOREIGN KEY (variant_id) REFERENCES product_variants (id) ON DELETE CASCADE,
    CONSTRAINT fk_cart_branch FOREIGN KEY (branch_id) REFERENCES store_branches (id)
);

CREATE TABLE IF NOT EXISTS orders (
    id           BIGINT        NOT NULL AUTO_INCREMENT PRIMARY KEY,
    code         VARCHAR(20)   NOT NULL UNIQUE,
    user_id      BIGINT        NOT NULL,
    branch_id    BIGINT        NOT NULL,
    status       VARCHAR(20)   NOT NULL,
    total        DECIMAL(12,0) NOT NULL,
    shipping_fee DECIMAL(12,0) NOT NULL DEFAULT 0,
    ship_name    VARCHAR(100)  NOT NULL,
    ship_phone   VARCHAR(20)   NOT NULL,
    ship_address VARCHAR(255)  NOT NULL,
    note         VARCHAR(500),
    created_at   DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT chk_orders_status CHECK (status IN ('PENDING', 'CONFIRMED', 'PROCESSING', 'SHIPPING', 'DELIVERED', 'COMPLETED', 'CANCELLED')),
    CONSTRAINT fk_orders_user FOREIGN KEY (user_id) REFERENCES users (id),
    CONSTRAINT fk_orders_branch FOREIGN KEY (branch_id) REFERENCES store_branches (id)
);

CREATE INDEX idx_orders_branch_status ON orders (branch_id, status, created_at);

CREATE TABLE IF NOT EXISTS order_items (
    id           BIGINT        NOT NULL AUTO_INCREMENT PRIMARY KEY,
    order_id     BIGINT        NOT NULL,
    variant_id   BIGINT,
    product_name VARCHAR(200)  NOT NULL,
    color        VARCHAR(30)   NOT NULL,
    size         VARCHAR(10)   NOT NULL,
    unit_price   DECIMAL(12,0) NOT NULL,
    quantity     INT           NOT NULL,
    CONSTRAINT chk_order_items_qty CHECK (quantity > 0),
    CONSTRAINT fk_order_items_order FOREIGN KEY (order_id) REFERENCES orders (id) ON DELETE CASCADE,
    CONSTRAINT fk_order_items_variant FOREIGN KEY (variant_id) REFERENCES product_variants (id) ON DELETE SET NULL
);

CREATE TABLE IF NOT EXISTS notifications (
    id         BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    user_id    BIGINT       NOT NULL,
    message    VARCHAR(255) NOT NULL,
    link       VARCHAR(255),
    is_read    BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT fk_notifications_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
);

CREATE INDEX idx_notifications_user ON notifications (user_id, created_at);

CREATE TABLE IF NOT EXISTS chat_messages (
    id          BIGINT        NOT NULL AUTO_INCREMENT PRIMARY KEY,
    customer_id BIGINT        NOT NULL,
    sender_id   BIGINT        NOT NULL,
    content     VARCHAR(1000) NOT NULL,
    created_at  DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT fk_chat_customer FOREIGN KEY (customer_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_chat_sender FOREIGN KEY (sender_id) REFERENCES users (id) ON DELETE CASCADE
);

CREATE INDEX idx_chat_customer ON chat_messages (customer_id, created_at);


-- =============================================================
-- V2: Mở rộng chi nhánh, sổ địa chỉ khách hàng, đặt lại mật khẩu
-- =============================================================

ALTER TABLE store_branches ADD COLUMN email VARCHAR(100);
ALTER TABLE store_branches ADD COLUMN manager_name VARCHAR(100);
ALTER TABLE store_branches ADD COLUMN opening_hours VARCHAR(100);

CREATE TABLE user_addresses (
    id             BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    user_id        BIGINT       NOT NULL,
    recipient_name VARCHAR(100) NOT NULL,
    phone          VARCHAR(20)  NOT NULL,
    address_line   VARCHAR(255) NOT NULL,
    ward           VARCHAR(100),
    district       VARCHAR(100),
    city           VARCHAR(100),
    is_default     BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at     DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT fk_addresses_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
);
CREATE INDEX idx_addresses_user ON user_addresses (user_id);

CREATE TABLE password_reset_tokens (
    id         BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    user_id    BIGINT       NOT NULL,
    token_hash VARCHAR(100) NOT NULL UNIQUE,
    expires_at DATETIME(6)  NOT NULL,
    used       BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT fk_reset_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
);


-- =============================================================
-- V3: Tồn kho nâng cao, lịch sử biến động kho, điều chuyển chi nhánh
-- =============================================================

ALTER TABLE branch_inventory ADD COLUMN reserved_quantity INT NOT NULL DEFAULT 0;
ALTER TABLE branch_inventory ADD COLUMN low_stock_threshold INT NOT NULL DEFAULT 3;
ALTER TABLE branch_inventory ADD COLUMN low_stock_alerted BOOLEAN NOT NULL DEFAULT FALSE;

CREATE TABLE inventory_transactions (
    id              BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    code            VARCHAR(32)  NOT NULL UNIQUE,
    branch_id       BIGINT       NOT NULL,
    variant_id      BIGINT       NOT NULL,
    type            VARCHAR(25)  NOT NULL,
    quantity_before INT          NOT NULL,
    quantity_change INT          NOT NULL,
    quantity_after  INT          NOT NULL,
    actor_id        BIGINT,
    reference_type  VARCHAR(30),
    reference_id    BIGINT,
    reason          VARCHAR(255),
    created_at      DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT chk_inv_tx_type CHECK (type IN ('IMPORT', 'EXPORT', 'SALE', 'ORDER_CANCEL', 'RETURN_RESTOCK', 'TRANSFER_OUT', 'TRANSFER_IN', 'ADJUSTMENT')),
    CONSTRAINT fk_inv_tx_branch FOREIGN KEY (branch_id) REFERENCES store_branches (id),
    CONSTRAINT fk_inv_tx_variant FOREIGN KEY (variant_id) REFERENCES product_variants (id) ON DELETE CASCADE,
    CONSTRAINT fk_inv_tx_actor FOREIGN KEY (actor_id) REFERENCES users (id) ON DELETE SET NULL
);
CREATE INDEX idx_inv_tx_branch_time ON inventory_transactions (branch_id, created_at);
CREATE INDEX idx_inv_tx_variant ON inventory_transactions (variant_id, created_at);

CREATE TABLE stock_transfers (
    id               BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    code             VARCHAR(32)  NOT NULL UNIQUE,
    source_branch_id BIGINT       NOT NULL,
    target_branch_id BIGINT       NOT NULL,
    status           VARCHAR(20)  NOT NULL,
    created_by_id    BIGINT       NOT NULL,
    approved_by_id   BIGINT,
    dispatched_by_id BIGINT,
    received_by_id   BIGINT,
    note             VARCHAR(500),
    discrepancy_note VARCHAR(500),
    version          BIGINT       NOT NULL DEFAULT 0,
    created_at       DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at       DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    dispatched_at    DATETIME(6),
    received_at      DATETIME(6),
    CONSTRAINT chk_transfer_status CHECK (status IN ('DRAFT', 'PENDING', 'APPROVED', 'IN_TRANSIT', 'RECEIVED', 'REJECTED', 'CANCELLED')),
    CONSTRAINT chk_transfer_branches CHECK (source_branch_id <> target_branch_id),
    CONSTRAINT fk_transfer_src FOREIGN KEY (source_branch_id) REFERENCES store_branches (id),
    CONSTRAINT fk_transfer_dst FOREIGN KEY (target_branch_id) REFERENCES store_branches (id),
    CONSTRAINT fk_transfer_creator FOREIGN KEY (created_by_id) REFERENCES users (id),
    CONSTRAINT fk_transfer_approver FOREIGN KEY (approved_by_id) REFERENCES users (id),
    CONSTRAINT fk_transfer_dispatcher FOREIGN KEY (dispatched_by_id) REFERENCES users (id),
    CONSTRAINT fk_transfer_receiver FOREIGN KEY (received_by_id) REFERENCES users (id)
);
CREATE INDEX idx_transfer_status ON stock_transfers (status, created_at);

CREATE TABLE stock_transfer_items (
    id                BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    transfer_id       BIGINT NOT NULL,
    variant_id        BIGINT NOT NULL,
    quantity          INT    NOT NULL,
    received_quantity INT,
    CONSTRAINT chk_transfer_item_qty CHECK (quantity > 0),
    CONSTRAINT fk_transfer_item_transfer FOREIGN KEY (transfer_id) REFERENCES stock_transfers (id) ON DELETE CASCADE,
    CONSTRAINT fk_transfer_item_variant FOREIGN KEY (variant_id) REFERENCES product_variants (id) ON DELETE CASCADE
);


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


-- =============================================================
-- V5: Đơn hàng nâng cao, lịch sử trạng thái, thanh toán, đổi trả, realtime
-- =============================================================

ALTER TABLE orders ADD COLUMN discount_amount DECIMAL(12,0) NOT NULL DEFAULT 0;
ALTER TABLE orders ADD COLUMN voucher_code VARCHAR(50);
ALTER TABLE orders ADD COLUMN delivery_method VARCHAR(20) NOT NULL DEFAULT 'STANDARD';
ALTER TABLE orders ADD COLUMN payment_method VARCHAR(20) NOT NULL DEFAULT 'COD';
ALTER TABLE orders ADD COLUMN payment_status VARCHAR(20) NOT NULL DEFAULT 'UNPAID';
ALTER TABLE orders ADD COLUMN tracking_code VARCHAR(60);

CREATE TABLE order_status_history (
    id            BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    order_id      BIGINT       NOT NULL,
    old_status    VARCHAR(20),
    new_status    VARCHAR(20)  NOT NULL,
    changed_by_id BIGINT,
    note          VARCHAR(500),
    created_at    DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT fk_osh_order FOREIGN KEY (order_id) REFERENCES orders (id) ON DELETE CASCADE,
    CONSTRAINT fk_osh_actor FOREIGN KEY (changed_by_id) REFERENCES users (id) ON DELETE SET NULL
);
CREATE INDEX idx_osh_order ON order_status_history (order_id, created_at);

CREATE TABLE payments (
    id                     BIGINT        NOT NULL AUTO_INCREMENT PRIMARY KEY,
    order_id               BIGINT        NOT NULL,
    transaction_ref        VARCHAR(64)   NOT NULL UNIQUE,
    provider               VARCHAR(20)   NOT NULL,
    amount                 DECIMAL(12,0) NOT NULL,
    status                 VARCHAR(20)   NOT NULL,
    gateway_transaction_no VARCHAR(100),
    response_code          VARCHAR(20),
    note                   VARCHAR(500),
    paid_at                DATETIME(6),
    created_at             DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT chk_payment_provider CHECK (provider IN ('COD', 'VNPAY')),
    CONSTRAINT chk_payment_status CHECK (status IN ('PENDING', 'PAID', 'FAILED', 'REFUNDED', 'CANCELLED')),
    CONSTRAINT fk_payment_order FOREIGN KEY (order_id) REFERENCES orders (id) ON DELETE CASCADE
);
CREATE INDEX idx_payment_order ON payments (order_id);

CREATE TABLE return_requests (
    id                    BIGINT        NOT NULL AUTO_INCREMENT PRIMARY KEY,
    code                  VARCHAR(32)   NOT NULL UNIQUE,
    order_id              BIGINT        NOT NULL,
    user_id               BIGINT        NOT NULL,
    branch_id             BIGINT        NOT NULL,
    type                  VARCHAR(20)   NOT NULL DEFAULT 'RETURN',
    status                VARCHAR(20)   NOT NULL DEFAULT 'PENDING',
    reason                VARCHAR(100)  NOT NULL,
    description           VARCHAR(1000),
    proof_image_url       VARCHAR(500),
    proof_image_public_id VARCHAR(255),
    refund_amount         DECIMAL(12,0) NOT NULL DEFAULT 0,
    admin_note            VARCHAR(500),
    restocked             BOOLEAN       NOT NULL DEFAULT FALSE,
    handled_by_id         BIGINT,
    created_at            DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at            DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT chk_return_type CHECK (type IN ('RETURN', 'EXCHANGE')),
    CONSTRAINT chk_return_status CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED', 'RECEIVED', 'RESTOCKED', 'REFUNDED')),
    CONSTRAINT fk_return_order FOREIGN KEY (order_id) REFERENCES orders (id),
    CONSTRAINT fk_return_user FOREIGN KEY (user_id) REFERENCES users (id),
    CONSTRAINT fk_return_branch FOREIGN KEY (branch_id) REFERENCES store_branches (id),
    CONSTRAINT fk_return_handler FOREIGN KEY (handled_by_id) REFERENCES users (id) ON DELETE SET NULL
);
CREATE INDEX idx_return_branch_status ON return_requests (branch_id, status, created_at);

CREATE TABLE return_items (
    id                BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    return_request_id BIGINT NOT NULL,
    order_item_id     BIGINT NOT NULL,
    quantity          INT    NOT NULL,
    CONSTRAINT chk_return_item_qty CHECK (quantity > 0),
    CONSTRAINT fk_ret_item_req FOREIGN KEY (return_request_id) REFERENCES return_requests (id) ON DELETE CASCADE,
    CONSTRAINT fk_ret_item_oi FOREIGN KEY (order_item_id) REFERENCES order_items (id) ON DELETE CASCADE
);

ALTER TABLE notifications ADD COLUMN type VARCHAR(30) NOT NULL DEFAULT 'SYSTEM';
ALTER TABLE chat_messages ADD COLUMN is_read BOOLEAN NOT NULL DEFAULT FALSE;


-- =============================================================
-- V6: Quản lý hình ảnh theo sản phẩm và màu sắc (động cho mọi sản phẩm & màu)
-- Không tạo bảng trùng ProductImage; mở rộng product_images và thêm product_colors.
-- =============================================================

CREATE TABLE product_colors (
    id           BIGINT      NOT NULL AUTO_INCREMENT PRIMARY KEY,
    product_id   BIGINT      NOT NULL,
    color_code   VARCHAR(60) NOT NULL,
    display_name VARCHAR(50) NOT NULL,
    hex_code     VARCHAR(16),
    sort_order   INT         NOT NULL DEFAULT 0,
    active       BOOLEAN     NOT NULL DEFAULT TRUE,
    CONSTRAINT uk_product_color UNIQUE (product_id, color_code),
    CONSTRAINT fk_pcolor_product FOREIGN KEY (product_id) REFERENCES products (id) ON DELETE CASCADE
);

CREATE INDEX idx_pcolor_product ON product_colors (product_id, sort_order);

ALTER TABLE product_variants ADD COLUMN product_color_id BIGINT;
ALTER TABLE product_variants ADD CONSTRAINT fk_variant_pcolor FOREIGN KEY (product_color_id) REFERENCES product_colors (id) ON DELETE SET NULL;

ALTER TABLE product_images ADD COLUMN product_color_id BIGINT;
ALTER TABLE product_images ADD COLUMN active BOOLEAN NOT NULL DEFAULT TRUE;
ALTER TABLE product_images ADD CONSTRAINT fk_pimg_pcolor FOREIGN KEY (product_color_id) REFERENCES product_colors (id) ON DELETE SET NULL;

CREATE INDEX idx_pimg_product_color ON product_images (product_id, product_color_id, sort_order);
