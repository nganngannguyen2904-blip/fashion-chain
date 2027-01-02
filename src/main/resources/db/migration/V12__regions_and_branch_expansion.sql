-- V12: Mở rộng cấu trúc 3 Miền (regions) -> Chi nhánh (store_branches) & vai trò REGION_MANAGER (users)
-- Tương thích MySQL 8.0 và H2 (MODE=MySQL), không xóa hoặc thay đổi ID dữ liệu hiện có.

CREATE TABLE regions (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    region_code VARCHAR(32) NOT NULL UNIQUE,
    region_name VARCHAR(100) NOT NULL UNIQUE,
    description VARCHAR(500),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    display_order INT NOT NULL DEFAULT 0,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
);

INSERT INTO regions (region_code, region_name, description, active, display_order)
SELECT 'NORTH', 'Miền Bắc', 'Khu vực phía Bắc: NẾP Hà Nội và NẾP Hải Phòng', TRUE, 1
WHERE NOT EXISTS (SELECT 1 FROM regions WHERE region_code = 'NORTH');

INSERT INTO regions (region_code, region_name, description, active, display_order)
SELECT 'CENTRAL', 'Miền Trung', 'Khu vực miền Trung: NẾP Đà Nẵng và NẾP Huế', TRUE, 2
WHERE NOT EXISTS (SELECT 1 FROM regions WHERE region_code = 'CENTRAL');

INSERT INTO regions (region_code, region_name, description, active, display_order)
SELECT 'SOUTH', 'Miền Nam', 'Khu vực phía Nam: NẾP Sài Gòn – Trung tâm, NẾP Sài Gòn – Thảo Điền và NẾP Cần Thơ', TRUE, 3
WHERE NOT EXISTS (SELECT 1 FROM regions WHERE region_code = 'SOUTH');

-- Mở rộng bảng store_branches: branch_code, region_id, city, ward, image_url, latitude, longitude, demo_location
ALTER TABLE store_branches ADD COLUMN branch_code VARCHAR(32);
ALTER TABLE store_branches ADD COLUMN region_id BIGINT;
ALTER TABLE store_branches ADD COLUMN city VARCHAR(100);
ALTER TABLE store_branches ADD COLUMN ward VARCHAR(100);
ALTER TABLE store_branches ADD COLUMN image_url VARCHAR(500);
ALTER TABLE store_branches ADD COLUMN latitude DECIMAL(10, 7);
ALTER TABLE store_branches ADD COLUMN longitude DECIMAL(10, 7);
ALTER TABLE store_branches ADD COLUMN demo_location BOOLEAN NOT NULL DEFAULT TRUE;

ALTER TABLE store_branches ADD CONSTRAINT uq_store_branches_code UNIQUE (branch_code);
ALTER TABLE store_branches ADD CONSTRAINT fk_store_branches_region FOREIGN KEY (region_id) REFERENCES regions (id);

-- Gán miền mặc định cho 3 chi nhánh hiện hữu (id 1=Bắc, 2=Trung, 3=Nam) nếu đã tồn tại
UPDATE store_branches SET branch_code = 'HN', region_id = (SELECT id FROM regions WHERE region_code = 'NORTH'), city = 'Hà Nội'
WHERE id = 1 AND branch_code IS NULL;

UPDATE store_branches SET branch_code = 'DN', region_id = (SELECT id FROM regions WHERE region_code = 'CENTRAL'), city = 'Đà Nẵng'
WHERE id = 2 AND branch_code IS NULL;

UPDATE store_branches SET branch_code = 'SG-CENTRAL', region_id = (SELECT id FROM regions WHERE region_code = 'SOUTH'), city = 'TP. Hồ Chí Minh'
WHERE id = 3 AND branch_code IS NULL;

-- Mở rộng bảng users: thêm region_id và cho phép vai trò REGION_MANAGER
ALTER TABLE users ADD COLUMN region_id BIGINT;
ALTER TABLE users ADD CONSTRAINT fk_users_region FOREIGN KEY (region_id) REFERENCES regions (id);

ALTER TABLE users DROP CONSTRAINT chk_users_role;
ALTER TABLE users ADD CONSTRAINT chk_users_role CHECK (role IN ('ADMIN', 'REGION_MANAGER', 'BRANCH_MANAGER', 'STAFF', 'CUSTOMER'));
