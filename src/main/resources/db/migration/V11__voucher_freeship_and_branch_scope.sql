-- V11: Mở rộng CHECK constraint bảng vouchers để hỗ trợ FREESHIP và phạm vi áp dụng theo chi nhánh (BRANCH).
ALTER TABLE vouchers DROP CONSTRAINT chk_voucher_type;
ALTER TABLE vouchers ADD CONSTRAINT chk_voucher_type CHECK (discount_type IN ('PERCENT', 'FIXED', 'FREESHIP'));

ALTER TABLE vouchers DROP CONSTRAINT chk_voucher_scope;
ALTER TABLE vouchers ADD CONSTRAINT chk_voucher_scope CHECK (scope_type IN ('ALL', 'CATEGORY', 'PRODUCT', 'BRANCH'));
