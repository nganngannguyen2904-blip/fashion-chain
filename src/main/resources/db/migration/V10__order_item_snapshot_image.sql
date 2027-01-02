-- V10: Snapshot ảnh theo màu & SKU tại thời điểm đặt hàng để đơn hàng cũ không bị đổi khi Admin sửa ảnh/màu sản phẩm.
ALTER TABLE order_items ADD COLUMN image_url VARCHAR(500);
ALTER TABLE order_items ADD COLUMN sku VARCHAR(64);
