-- V13: Khu vực điều phối (Fulfillment Zone), chính sách khoảng cách/thời gian điều chuyển & liên kết đơn hàng.
-- Tương thích MySQL 8.0 và H2 (MODE=MySQL).

ALTER TABLE store_branches ADD COLUMN fulfillment_zone VARCHAR(64);
ALTER TABLE store_branches ADD COLUMN transfer_enabled BOOLEAN NOT NULL DEFAULT TRUE;

CREATE TABLE transfer_policies (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    max_distance_km DECIMAL(8, 2) NOT NULL DEFAULT 30.00,
    max_transit_minutes INT NOT NULL DEFAULT 60,
    max_transfer_cost DECIMAL(12, 0) NOT NULL DEFAULT 150000,
    require_same_zone BOOLEAN NOT NULL DEFAULT TRUE,
    allow_cross_region_exception BOOLEAN NOT NULL DEFAULT TRUE,
    avg_speed_kmh DECIMAL(5, 2) NOT NULL DEFAULT 25.00,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
);

INSERT INTO transfer_policies (max_distance_km, max_transit_minutes, max_transfer_cost, require_same_zone, allow_cross_region_exception, avg_speed_kmh)
SELECT 30.00, 60, 150000, TRUE, TRUE, 25.00
WHERE NOT EXISTS (SELECT 1 FROM transfer_policies);

ALTER TABLE stock_transfers ADD COLUMN related_order_id BIGINT;
ALTER TABLE stock_transfers ADD COLUMN special_approval_required BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE stock_transfers ADD COLUMN exception_reason VARCHAR(500);
ALTER TABLE stock_transfers ADD COLUMN estimated_distance_km DECIMAL(8, 2);
ALTER TABLE stock_transfers ADD COLUMN estimated_transit_minutes INT;
ALTER TABLE stock_transfers ADD COLUMN estimated_cost DECIMAL(12, 0);

ALTER TABLE stock_transfers ADD CONSTRAINT fk_transfer_related_order FOREIGN KEY (related_order_id) REFERENCES orders (id);
