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
