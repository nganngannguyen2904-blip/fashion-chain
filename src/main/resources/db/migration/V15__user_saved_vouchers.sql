-- V15: Bảng lưu mã giảm giá đã lưu theo tài khoản khách hàng (đồng bộ đa thiết bị thay vì chỉ lưu localStorage).
CREATE TABLE user_saved_vouchers (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    voucher_code VARCHAR(40) NOT NULL,
    label VARCHAR(200) NULL,
    saved_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_user_saved_voucher UNIQUE (user_id, voucher_code),
    CONSTRAINT fk_saved_voucher_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);
CREATE INDEX idx_user_saved_vouchers_user ON user_saved_vouchers(user_id, saved_at);
