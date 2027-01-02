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
