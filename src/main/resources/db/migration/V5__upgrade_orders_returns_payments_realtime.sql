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
