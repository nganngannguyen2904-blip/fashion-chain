-- V7: Phong cách của sản phẩm, dùng cho menu và bộ lọc (xem enum ProductStyle).
ALTER TABLE products ADD COLUMN style VARCHAR(20) NOT NULL DEFAULT 'BASIC';
