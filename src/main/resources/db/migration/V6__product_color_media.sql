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
