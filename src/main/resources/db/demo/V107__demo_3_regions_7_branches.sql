-- V107: Chuẩn hóa cơ cấu 3 Miền – 3 Chi nhánh thương mại của NẾP (Hà Nội, Đà Nẵng, TP.HCM).
-- Mọi địa điểm chưa có cửa hàng vật lý thật đều được đánh dấu rõ demo_location = TRUE.

-- 1. Chuẩn hóa 3 chi nhánh hiện có (giữ nguyên ID 1, 2, 3 để bảo toàn toàn bộ đơn hàng, tồn kho và nhân sự)
UPDATE store_branches
SET name = 'NẾP Hà Nội',
    branch_code = 'HN',
    region_id = (SELECT id FROM regions WHERE region_code = 'NORTH'),
    city = 'Hà Nội',
    address = '25 Tràng Tiền, Hoàn Kiếm, Hà Nội',
    opening_hours = '09:00 – 21:30',
    image_url = '/images/banners/banner-xuan-he-2027.jpg',
    demo_location = TRUE
WHERE id = 1;

UPDATE store_branches
SET name = 'NẾP Đà Nẵng',
    branch_code = 'DN',
    region_id = (SELECT id FROM regions WHERE region_code = 'CENTRAL'),
    city = 'Đà Nẵng',
    address = '112 Bạch Đằng, Hải Châu, Đà Nẵng',
    opening_hours = '09:00 – 21:30',
    image_url = '/images/banners/trang-chu-hero.jpg',
    demo_location = TRUE
WHERE id = 2;

UPDATE store_branches
SET name = 'NẾP TP.HCM',
    branch_code = 'SG-CENTRAL',
    region_id = (SELECT id FROM regions WHERE region_code = 'SOUTH'),
    city = 'TP. Hồ Chí Minh',
    address = '68 Lê Lợi, Quận 1, TP. Hồ Chí Minh',
    opening_hours = '09:00 – 22:00',
    image_url = '/images/banners/banner-noi-bat-2027.jpg',
    demo_location = TRUE
WHERE id = 3;
