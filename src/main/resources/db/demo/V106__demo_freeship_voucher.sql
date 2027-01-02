-- V106: Bổ sung mã giảm giá miễn phí vận chuyển FREESHIP cho môi trường demo
INSERT INTO vouchers (
    code, name, description, discount_type, discount_value, min_order_amount, max_discount,
    start_at, end_at, max_uses, used_count, per_user_limit, scope_type, scope_id, active
)
SELECT 'FREESHIP', 'Miễn phí vận chuyển', 'Giảm tối đa 50.000 ₫ phí giao hàng cho đơn từ 200.000 ₫',
       'FREESHIP', 50000, 200000, 50000,
       '2025-01-01 00:00:00', '2028-12-31 23:59:59', 500, 0, 5, 'ALL', NULL, TRUE
WHERE NOT EXISTS (SELECT 1 FROM vouchers WHERE code = 'FREESHIP');
