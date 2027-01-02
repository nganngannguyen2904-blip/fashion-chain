-- V8: Phân loại giới tính sản phẩm (Nam / Nữ / Unisex) cho menu và bộ lọc (xem enum ProductGender).
ALTER TABLE products ADD COLUMN gender VARCHAR(16) NOT NULL DEFAULT 'UNISEX';
