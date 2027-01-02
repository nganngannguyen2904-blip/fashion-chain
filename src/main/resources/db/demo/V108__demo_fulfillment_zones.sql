-- V108: Gán khu vực điều phối (Fulfillment Zone) và tọa độ tham chiếu cho 7 chi nhánh NẾP.
-- Chỉ NẾP Sài Gòn – Trung tâm & NẾP Sài Gòn – Thảo Điền thuộc cùng khu vực HCM_METRO (~6.5 km) -> đủ điều kiện điều chuyển thông thường.
-- Các chi nhánh ở xa (Hà Nội vs Hải Phòng ~105 km, Đà Nẵng vs Huế ~95 km, Sài Gòn vs Cần Thơ ~169 km) thuộc khu vực độc lập -> KHÔNG tự động đề xuất điều chuyển.

UPDATE store_branches SET fulfillment_zone = 'HN_LOCAL', latitude = 21.0245000, longitude = 105.8530000, transfer_enabled = TRUE WHERE branch_code = 'HN';
UPDATE store_branches SET fulfillment_zone = 'HP_LOCAL', latitude = 20.8561000, longitude = 106.6822000, transfer_enabled = TRUE WHERE branch_code = 'HP';
UPDATE store_branches SET fulfillment_zone = 'DN_LOCAL', latitude = 16.0678000, longitude = 108.2208000, transfer_enabled = TRUE WHERE branch_code = 'DN';
UPDATE store_branches SET fulfillment_zone = 'HUE_LOCAL', latitude = 16.4637000, longitude = 107.5909000, transfer_enabled = TRUE WHERE branch_code = 'HUE';
UPDATE store_branches SET fulfillment_zone = 'HCM_METRO', latitude = 10.7731000, longitude = 106.7010000, transfer_enabled = TRUE WHERE branch_code = 'SG-CENTRAL';
UPDATE store_branches SET fulfillment_zone = 'HCM_METRO', latitude = 10.8048000, longitude = 106.7335000, transfer_enabled = TRUE WHERE branch_code = 'SG-THAODIEN';
UPDATE store_branches SET fulfillment_zone = 'CT_LOCAL', latitude = 10.0342000, longitude = 105.7876000, transfer_enabled = TRUE WHERE branch_code = 'CT';
