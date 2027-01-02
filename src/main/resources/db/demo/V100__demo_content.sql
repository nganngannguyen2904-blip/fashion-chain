-- Nội dung demo của NẾP: ảnh theo màu, mô tả sản phẩm, tên chi nhánh.
-- Profile demo tự nạp qua Flyway. Với MySQL, chạy tay sau database/data.sql (xem README).
-- Chạy lại nhiều lần không sinh dữ liệu trùng. Ảnh Pexels, đối chiếu ở docs/PRODUCT_IMAGES.md.

-- 0. Tạo màu từ biến thể ngay tại đây để ảnh gắn được mà không phải chờ ứng dụng khởi động lần đầu
INSERT INTO product_colors (product_id, color_code, display_name, sort_order, active)
SELECT c.product_id, c.color_code, c.color, ROW_NUMBER() OVER (PARTITION BY c.product_id ORDER BY c.first_id) - 1, 1
FROM (
    SELECT v.product_id, v.color, MIN(v.id) AS first_id,
           CASE v.color
               WHEN 'Đen' THEN 'den'
               WHEN 'Trắng' THEN 'trang'
               WHEN 'Xám' THEN 'xam'
               WHEN 'Đỏ' THEN 'do'
               WHEN 'Be' THEN 'be'
               WHEN 'Xanh navy' THEN 'xanh-navy'
               WHEN 'Xanh nhạt' THEN 'xanh-nhat'
               WHEN 'Xanh đậm' THEN 'xanh-dam'
               WHEN 'Xanh lá' THEN 'xanh-la'
               WHEN 'Hồng' THEN 'hong'
               WHEN 'Kem' THEN 'kem'
               WHEN 'Rêu' THEN 'reu'
               WHEN 'Nâu' THEN 'nau'
               WHEN 'Vàng' THEN 'vang'
               WHEN 'Xanh' THEN 'xanh'
           END AS color_code
    FROM product_variants v
    WHERE v.product_id <= 24
    GROUP BY v.product_id, v.color
) c
WHERE c.color_code IS NOT NULL
  AND NOT EXISTS (SELECT 1 FROM product_colors pc WHERE pc.product_id = c.product_id AND pc.color_code = c.color_code);

-- 1. Mã HEX chuẩn cho toàn bộ product_colors hiện có
UPDATE product_colors SET hex_code = '#1C1C1C' WHERE color_code = 'den';
UPDATE product_colors SET hex_code = '#F7F7F5' WHERE color_code = 'trang';
UPDATE product_colors SET hex_code = '#8E9299' WHERE color_code = 'xam';
UPDATE product_colors SET hex_code = '#B91C1C' WHERE color_code = 'do';
UPDATE product_colors SET hex_code = '#D8C8B4' WHERE color_code = 'be';
UPDATE product_colors SET hex_code = '#1E2F4D' WHERE color_code = 'xanh-navy';
UPDATE product_colors SET hex_code = '#8BB3D9' WHERE color_code = 'xanh-nhat';
UPDATE product_colors SET hex_code = '#1F3A5F' WHERE color_code = 'xanh-dam';
UPDATE product_colors SET hex_code = '#2F6F4E' WHERE color_code = 'xanh-la';
UPDATE product_colors SET hex_code = '#E6A4B4' WHERE color_code = 'hong';
UPDATE product_colors SET hex_code = '#F3EAD8' WHERE color_code = 'kem';
UPDATE product_colors SET hex_code = '#4A5D43' WHERE color_code = 'reu';
UPDATE product_colors SET hex_code = '#6F4E37' WHERE color_code = 'nau';
UPDATE product_colors SET hex_code = '#E5B84B' WHERE color_code = 'vang';
UPDATE product_colors SET hex_code = '#3B74A8' WHERE color_code = 'xanh';

-- 2. Dọn sạch bộ ảnh demo cũ trước khi nạp lại
DELETE FROM product_images WHERE public_id LIKE 'demo-color:%';

-- 3. Ảnh đại diện (trang danh sách) = ảnh chính của màu mặc định
UPDATE products SET image_url = '/images/products/ao-thun-basic-cotton-trang-1.jpg' WHERE id = 1;
UPDATE products SET image_url = '/images/products/ao-thun-oversize-graphic-den-1.jpg' WHERE id = 2;
UPDATE products SET image_url = '/images/products/ao-thun-polo-pique-xanh-navy-1.jpg' WHERE id = 3;
UPDATE products SET image_url = '/images/products/ao-thun-raglan-the-thao-xam-1.jpg' WHERE id = 4;
UPDATE products SET image_url = '/images/products/ao-so-mi-oxford-dai-tay-trang-1.jpg' WHERE id = 5;
UPDATE products SET image_url = '/images/products/ao-so-mi-linen-co-tau-be-1.jpg' WHERE id = 6;
UPDATE products SET image_url = '/images/products/ao-so-mi-ke-caro-flannel-do-1.jpg' WHERE id = 7;
UPDATE products SET image_url = '/images/products/ao-so-mi-lua-nu-hong-1.jpg' WHERE id = 8;
UPDATE products SET image_url = '/images/products/quan-jeans-slim-fit-xanh-dam-1.jpg' WHERE id = 9;
UPDATE products SET image_url = '/images/products/quan-jeans-straight-xanh-nhat-1.jpg' WHERE id = 10;
UPDATE products SET image_url = '/images/products/quan-jeans-baggy-xanh-nhat-1.jpg' WHERE id = 11;
UPDATE products SET image_url = '/images/products/quan-jeans-rach-goi-xanh-dam-1.jpg' WHERE id = 12;
UPDATE products SET image_url = '/images/products/quan-kaki-chinos-be-1.jpg' WHERE id = 13;
UPDATE products SET image_url = '/images/products/quan-kaki-jogger-den-1.jpg' WHERE id = 14;
UPDATE products SET image_url = '/images/products/quan-kaki-quan-short-kaki-be-1.jpg' WHERE id = 15;
UPDATE products SET image_url = '/images/products/quan-kaki-ong-suong-nau-1.jpg' WHERE id = 16;
UPDATE products SET image_url = '/images/products/vay-dam-dam-hoa-vintage-vang-1.jpg' WHERE id = 17;
UPDATE products SET image_url = '/images/products/vay-dam-dam-suong-cong-so-den-1.jpg' WHERE id = 18;
UPDATE products SET image_url = '/images/products/vay-dam-chan-vay-chu-a-den-1.jpg' WHERE id = 19;
UPDATE products SET image_url = '/images/products/vay-dam-dam-maxi-di-bien-trang-1.jpg' WHERE id = 20;
UPDATE products SET image_url = '/images/products/ao-khoac-bomber-den-1.jpg' WHERE id = 21;
UPDATE products SET image_url = '/images/products/ao-khoac-jeans-xanh-nhat-1.jpg' WHERE id = 22;
UPDATE products SET image_url = '/images/products/ao-khoac-gio-2-lop-xanh-navy-1.jpg' WHERE id = 23;
UPDATE products SET image_url = '/images/products/ao-khoac-ao-blazer-basic-den-1.jpg' WHERE id = 24;

-- 4. Bộ ảnh theo màu: mỗi sản phẩm một kiểu dáng, đúng tên màu (đã rà soát bằng mắt 2026-12-22)
INSERT INTO product_images (product_id, product_color_id, color, image_url, public_id, sort_order, is_primary, active)
SELECT pc.product_id, pc.id, pc.display_name, d.image_url, d.pub_id, d.sort_order, d.is_primary, 1
FROM product_colors pc
JOIN (
    SELECT 1 AS pid, 'trang' AS code, '/images/products/ao-thun-basic-cotton-trang-1.jpg' AS image_url, 'demo-color:p01-trang-1' AS pub_id, 0 AS sort_order, 1 AS is_primary
    UNION ALL SELECT 1, 'trang', '/images/products/ao-thun-basic-cotton-trang-2.jpg', 'demo-color:p01-trang-2', 1, 0
    UNION ALL SELECT 1, 'den', '/images/products/ao-thun-basic-cotton-den-1.jpg', 'demo-color:p01-den-1', 0, 1
    UNION ALL SELECT 1, 'den', '/images/products/ao-thun-basic-cotton-den-2.jpg', 'demo-color:p01-den-2', 1, 0
    UNION ALL SELECT 2, 'den', '/images/products/ao-thun-oversize-graphic-den-1.jpg', 'demo-color:p02-den-1', 0, 1
    UNION ALL SELECT 2, 'den', '/images/products/ao-thun-oversize-graphic-den-2.jpg', 'demo-color:p02-den-2', 1, 0
    UNION ALL SELECT 2, 'xam', '/images/products/ao-thun-oversize-graphic-xam-1.jpg', 'demo-color:p02-xam-1', 0, 1
    UNION ALL SELECT 2, 'xam', '/images/products/ao-thun-oversize-graphic-xam-2.jpg', 'demo-color:p02-xam-2', 1, 0
    UNION ALL SELECT 3, 'xanh-navy', '/images/products/ao-thun-polo-pique-xanh-navy-1.jpg', 'demo-color:p03-xanh-navy-1', 0, 1
    UNION ALL SELECT 3, 'xanh-navy', '/images/products/ao-thun-polo-pique-xanh-navy-2.jpg', 'demo-color:p03-xanh-navy-2', 1, 0
    UNION ALL SELECT 3, 'trang', '/images/products/ao-thun-polo-pique-trang-1.jpg', 'demo-color:p03-trang-1', 0, 1
    UNION ALL SELECT 3, 'trang', '/images/products/ao-thun-polo-pique-trang-2.jpg', 'demo-color:p03-trang-2', 1, 0
    UNION ALL SELECT 4, 'xam', '/images/products/ao-thun-raglan-the-thao-xam-1.jpg', 'demo-color:p04-xam-1', 0, 1
    UNION ALL SELECT 4, 'xam', '/images/products/ao-thun-raglan-the-thao-xam-2.jpg', 'demo-color:p04-xam-2', 1, 0
    UNION ALL SELECT 4, 'xam', '/images/products/ao-thun-raglan-the-thao-xam-3.jpg', 'demo-color:p04-xam-3', 2, 0
    UNION ALL SELECT 4, 'xam', '/images/products/ao-thun-raglan-the-thao-xam-4.jpg', 'demo-color:p04-xam-4', 3, 0
    UNION ALL SELECT 4, 'do', '/images/products/ao-thun-raglan-the-thao-do-1.jpg', 'demo-color:p04-do-1', 0, 1
    UNION ALL SELECT 4, 'do', '/images/products/ao-thun-raglan-the-thao-do-2.jpg', 'demo-color:p04-do-2', 1, 0
    UNION ALL SELECT 4, 'do', '/images/products/ao-thun-raglan-the-thao-do-3.jpg', 'demo-color:p04-do-3', 2, 0
    UNION ALL SELECT 4, 'do', '/images/products/ao-thun-raglan-the-thao-do-4.jpg', 'demo-color:p04-do-4', 3, 0
    UNION ALL SELECT 5, 'trang', '/images/products/ao-so-mi-oxford-dai-tay-trang-1.jpg', 'demo-color:p05-trang-1', 0, 1
    UNION ALL SELECT 5, 'trang', '/images/products/ao-so-mi-oxford-dai-tay-trang-2.jpg', 'demo-color:p05-trang-2', 1, 0
    UNION ALL SELECT 5, 'xanh-nhat', '/images/products/ao-so-mi-oxford-dai-tay-xanh-nhat-1.jpg', 'demo-color:p05-xanh-nhat-1', 0, 1
    UNION ALL SELECT 5, 'xanh-nhat', '/images/products/ao-so-mi-oxford-dai-tay-xanh-nhat-2.jpg', 'demo-color:p05-xanh-nhat-2', 1, 0
    UNION ALL SELECT 6, 'be', '/images/products/ao-so-mi-linen-co-tau-be-1.jpg', 'demo-color:p06-be-1', 0, 1
    UNION ALL SELECT 6, 'be', '/images/products/ao-so-mi-linen-co-tau-be-2.jpg', 'demo-color:p06-be-2', 1, 0
    UNION ALL SELECT 6, 'trang', '/images/products/ao-so-mi-linen-co-tau-trang-1.jpg', 'demo-color:p06-trang-1', 0, 1
    UNION ALL SELECT 6, 'trang', '/images/products/ao-so-mi-linen-co-tau-trang-2.jpg', 'demo-color:p06-trang-2', 1, 0
    UNION ALL SELECT 7, 'do', '/images/products/ao-so-mi-ke-caro-flannel-do-1.jpg', 'demo-color:p07-do-1', 0, 1
    UNION ALL SELECT 7, 'do', '/images/products/ao-so-mi-ke-caro-flannel-do-2.jpg', 'demo-color:p07-do-2', 1, 0
    UNION ALL SELECT 7, 'xanh-la', '/images/products/ao-so-mi-ke-caro-flannel-xanh-la-1.jpg', 'demo-color:p07-xanh-la-1', 0, 1
    UNION ALL SELECT 7, 'xanh-la', '/images/products/ao-so-mi-ke-caro-flannel-xanh-la-2.jpg', 'demo-color:p07-xanh-la-2', 1, 0
    UNION ALL SELECT 8, 'hong', '/images/products/ao-so-mi-lua-nu-hong-1.jpg', 'demo-color:p08-hong-1', 0, 1
    UNION ALL SELECT 8, 'hong', '/images/products/ao-so-mi-lua-nu-hong-2.jpg', 'demo-color:p08-hong-2', 1, 0
    UNION ALL SELECT 8, 'kem', '/images/products/ao-so-mi-lua-nu-kem-1.jpg', 'demo-color:p08-kem-1', 0, 1
    UNION ALL SELECT 8, 'kem', '/images/products/ao-so-mi-lua-nu-kem-2.jpg', 'demo-color:p08-kem-2', 1, 0
    UNION ALL SELECT 9, 'xanh-dam', '/images/products/quan-jeans-slim-fit-xanh-dam-1.jpg', 'demo-color:p09-xanh-dam-1', 0, 1
    UNION ALL SELECT 9, 'xanh-dam', '/images/products/quan-jeans-slim-fit-xanh-dam-2.jpg', 'demo-color:p09-xanh-dam-2', 1, 0
    UNION ALL SELECT 9, 'den', '/images/products/quan-jeans-slim-fit-den-1.jpg', 'demo-color:p09-den-1', 0, 1
    UNION ALL SELECT 9, 'den', '/images/products/quan-jeans-slim-fit-den-2.jpg', 'demo-color:p09-den-2', 1, 0
    UNION ALL SELECT 10, 'xanh-nhat', '/images/products/quan-jeans-straight-xanh-nhat-1.jpg', 'demo-color:p10-xanh-nhat-1', 0, 1
    UNION ALL SELECT 10, 'xanh-nhat', '/images/products/quan-jeans-straight-xanh-nhat-2.jpg', 'demo-color:p10-xanh-nhat-2', 1, 0
    UNION ALL SELECT 10, 'xanh-dam', '/images/products/quan-jeans-straight-xanh-dam-1.jpg', 'demo-color:p10-xanh-dam-1', 0, 1
    UNION ALL SELECT 10, 'xanh-dam', '/images/products/quan-jeans-straight-xanh-dam-2.jpg', 'demo-color:p10-xanh-dam-2', 1, 0
    UNION ALL SELECT 11, 'xanh-nhat', '/images/products/quan-jeans-baggy-xanh-nhat-1.jpg', 'demo-color:p11-xanh-nhat-1', 0, 1
    UNION ALL SELECT 11, 'xanh-nhat', '/images/products/quan-jeans-baggy-xanh-nhat-2.jpg', 'demo-color:p11-xanh-nhat-2', 1, 0
    UNION ALL SELECT 11, 'xam', '/images/products/quan-jeans-baggy-xam-1.jpg', 'demo-color:p11-xam-1', 0, 1
    UNION ALL SELECT 11, 'xam', '/images/products/quan-jeans-baggy-xam-2.jpg', 'demo-color:p11-xam-2', 1, 0
    UNION ALL SELECT 12, 'xanh-dam', '/images/products/quan-jeans-rach-goi-xanh-dam-1.jpg', 'demo-color:p12-xanh-dam-1', 0, 1
    UNION ALL SELECT 12, 'xanh-dam', '/images/products/quan-jeans-rach-goi-xanh-dam-2.jpg', 'demo-color:p12-xanh-dam-2', 1, 0
    UNION ALL SELECT 12, 'den', '/images/products/quan-jeans-rach-goi-den-1.jpg', 'demo-color:p12-den-1', 0, 1
    UNION ALL SELECT 12, 'den', '/images/products/quan-jeans-rach-goi-den-2.jpg', 'demo-color:p12-den-2', 1, 0
    UNION ALL SELECT 13, 'be', '/images/products/quan-kaki-chinos-be-1.jpg', 'demo-color:p13-be-1', 0, 1
    UNION ALL SELECT 13, 'be', '/images/products/quan-kaki-chinos-be-2.jpg', 'demo-color:p13-be-2', 1, 0
    UNION ALL SELECT 13, 'xanh-navy', '/images/products/quan-kaki-chinos-xanh-navy-1.jpg', 'demo-color:p13-xanh-navy-1', 0, 1
    UNION ALL SELECT 13, 'xanh-navy', '/images/products/quan-kaki-chinos-xanh-navy-2.jpg', 'demo-color:p13-xanh-navy-2', 1, 0
    UNION ALL SELECT 14, 'den', '/images/products/quan-kaki-jogger-den-1.jpg', 'demo-color:p14-den-1', 0, 1
    UNION ALL SELECT 14, 'den', '/images/products/quan-kaki-jogger-den-2.jpg', 'demo-color:p14-den-2', 1, 0
    UNION ALL SELECT 14, 'reu', '/images/products/quan-kaki-jogger-reu-1.jpg', 'demo-color:p14-reu-1', 0, 1
    UNION ALL SELECT 14, 'reu', '/images/products/quan-kaki-jogger-reu-2.jpg', 'demo-color:p14-reu-2', 1, 0
    UNION ALL SELECT 15, 'be', '/images/products/quan-kaki-quan-short-kaki-be-1.jpg', 'demo-color:p15-be-1', 0, 1
    UNION ALL SELECT 15, 'be', '/images/products/quan-kaki-quan-short-kaki-be-2.jpg', 'demo-color:p15-be-2', 1, 0
    UNION ALL SELECT 15, 'xam', '/images/products/quan-kaki-quan-short-kaki-xam-1.jpg', 'demo-color:p15-xam-1', 0, 1
    UNION ALL SELECT 15, 'xam', '/images/products/quan-kaki-quan-short-kaki-xam-2.jpg', 'demo-color:p15-xam-2', 1, 0
    UNION ALL SELECT 16, 'nau', '/images/products/quan-kaki-ong-suong-nau-1.jpg', 'demo-color:p16-nau-1', 0, 1
    UNION ALL SELECT 16, 'nau', '/images/products/quan-kaki-ong-suong-nau-2.jpg', 'demo-color:p16-nau-2', 1, 0
    UNION ALL SELECT 16, 'den', '/images/products/quan-kaki-ong-suong-den-1.jpg', 'demo-color:p16-den-1', 0, 1
    UNION ALL SELECT 16, 'den', '/images/products/quan-kaki-ong-suong-den-2.jpg', 'demo-color:p16-den-2', 1, 0
    UNION ALL SELECT 17, 'vang', '/images/products/vay-dam-dam-hoa-vintage-vang-1.jpg', 'demo-color:p17-vang-1', 0, 1
    UNION ALL SELECT 17, 'vang', '/images/products/vay-dam-dam-hoa-vintage-vang-2.jpg', 'demo-color:p17-vang-2', 1, 0
    UNION ALL SELECT 17, 'xanh', '/images/products/vay-dam-dam-hoa-vintage-xanh-1.jpg', 'demo-color:p17-xanh-1', 0, 1
    UNION ALL SELECT 17, 'xanh', '/images/products/vay-dam-dam-hoa-vintage-xanh-2.jpg', 'demo-color:p17-xanh-2', 1, 0
    UNION ALL SELECT 18, 'den', '/images/products/vay-dam-dam-suong-cong-so-den-1.jpg', 'demo-color:p18-den-1', 0, 1
    UNION ALL SELECT 18, 'den', '/images/products/vay-dam-dam-suong-cong-so-den-2.jpg', 'demo-color:p18-den-2', 1, 0
    UNION ALL SELECT 18, 'be', '/images/products/vay-dam-dam-suong-cong-so-be-1.jpg', 'demo-color:p18-be-1', 0, 1
    UNION ALL SELECT 18, 'be', '/images/products/vay-dam-dam-suong-cong-so-be-2.jpg', 'demo-color:p18-be-2', 1, 0
    UNION ALL SELECT 19, 'den', '/images/products/vay-dam-chan-vay-chu-a-den-1.jpg', 'demo-color:p19-den-1', 0, 1
    UNION ALL SELECT 19, 'den', '/images/products/vay-dam-chan-vay-chu-a-den-2.jpg', 'demo-color:p19-den-2', 1, 0
    UNION ALL SELECT 19, 'kem', '/images/products/vay-dam-chan-vay-chu-a-kem-1.jpg', 'demo-color:p19-kem-1', 0, 1
    UNION ALL SELECT 19, 'kem', '/images/products/vay-dam-chan-vay-chu-a-kem-2.jpg', 'demo-color:p19-kem-2', 1, 0
    UNION ALL SELECT 20, 'trang', '/images/products/vay-dam-dam-maxi-di-bien-trang-1.jpg', 'demo-color:p20-trang-1', 0, 1
    UNION ALL SELECT 20, 'trang', '/images/products/vay-dam-dam-maxi-di-bien-trang-2.jpg', 'demo-color:p20-trang-2', 1, 0
    UNION ALL SELECT 20, 'hong', '/images/products/vay-dam-dam-maxi-di-bien-hong-1.jpg', 'demo-color:p20-hong-1', 0, 1
    UNION ALL SELECT 20, 'hong', '/images/products/vay-dam-dam-maxi-di-bien-hong-2.jpg', 'demo-color:p20-hong-2', 1, 0
    UNION ALL SELECT 21, 'den', '/images/products/ao-khoac-bomber-den-1.jpg', 'demo-color:p21-den-1', 0, 1
    UNION ALL SELECT 21, 'den', '/images/products/ao-khoac-bomber-den-2.jpg', 'demo-color:p21-den-2', 1, 0
    UNION ALL SELECT 21, 'reu', '/images/products/ao-khoac-bomber-reu-1.jpg', 'demo-color:p21-reu-1', 0, 1
    UNION ALL SELECT 21, 'reu', '/images/products/ao-khoac-bomber-reu-2.jpg', 'demo-color:p21-reu-2', 1, 0
    UNION ALL SELECT 22, 'xanh-nhat', '/images/products/ao-khoac-jeans-xanh-nhat-1.jpg', 'demo-color:p22-xanh-nhat-1', 0, 1
    UNION ALL SELECT 22, 'xanh-nhat', '/images/products/ao-khoac-jeans-xanh-nhat-2.jpg', 'demo-color:p22-xanh-nhat-2', 1, 0
    UNION ALL SELECT 22, 'xanh-dam', '/images/products/ao-khoac-jeans-xanh-dam-1.jpg', 'demo-color:p22-xanh-dam-1', 0, 1
    UNION ALL SELECT 22, 'xanh-dam', '/images/products/ao-khoac-jeans-xanh-dam-2.jpg', 'demo-color:p22-xanh-dam-2', 1, 0
    UNION ALL SELECT 23, 'xanh-navy', '/images/products/ao-khoac-gio-2-lop-xanh-navy-1.jpg', 'demo-color:p23-xanh-navy-1', 0, 1
    UNION ALL SELECT 23, 'xanh-navy', '/images/products/ao-khoac-gio-2-lop-xanh-navy-2.jpg', 'demo-color:p23-xanh-navy-2', 1, 0
    UNION ALL SELECT 23, 'den', '/images/products/ao-khoac-gio-2-lop-den-1.jpg', 'demo-color:p23-den-1', 0, 1
    UNION ALL SELECT 23, 'den', '/images/products/ao-khoac-gio-2-lop-den-2.jpg', 'demo-color:p23-den-2', 1, 0
    UNION ALL SELECT 24, 'den', '/images/products/ao-khoac-ao-blazer-basic-den-1.jpg', 'demo-color:p24-den-1', 0, 1
    UNION ALL SELECT 24, 'den', '/images/products/ao-khoac-ao-blazer-basic-den-2.jpg', 'demo-color:p24-den-2', 1, 0
    UNION ALL SELECT 24, 'be', '/images/products/ao-khoac-ao-blazer-basic-be-1.jpg', 'demo-color:p24-be-1', 0, 1
    UNION ALL SELECT 24, 'be', '/images/products/ao-khoac-ao-blazer-basic-be-2.jpg', 'demo-color:p24-be-2', 1, 0
) d ON pc.product_id = d.pid AND pc.color_code = d.code;

-- 5. Mô tả và chất liệu. Chỉ thay mô tả mẫu cũ, giữ nguyên sản phẩm bạn đã tự sửa trong trang quản trị
UPDATE products SET description = 'Áo thun cổ tròn dáng vừa người, mặc riêng hay lót trong sơ mi đều gọn. Vải dày vừa nên màu trắng ít lộ áo trong.', material = '100% cotton 240gsm' WHERE id = 1 AND description LIKE '%của Fashion Chain.%';
UPDATE products SET description = 'Áo phom rộng, vai trễ, tay dài gần tới khuỷu. Thích mặc vừa người thì bạn lấy nhỏ hơn một size.', material = '100% cotton 240gsm' WHERE id = 2 AND description LIKE '%của Fashion Chain.%';
UPDATE products SET description = 'Áo polo vải pique mắt chim, cổ dệt bo. Mặc với chinos là đi làm được, thay quần short thì hợp cuối tuần.', material = 'Cotton pique' WHERE id = 3 AND description LIKE '%của Fashion Chain.%';
UPDATE products SET description = 'Tay raglan nối chéo từ cổ xuống nách nên cử động vai dễ hơn áo thun thường. Hợp để tập nhẹ hoặc mặc ở nhà.', material = 'Cotton pha polyester' WHERE id = 4 AND description LIKE '%của Fashion Chain.%';
UPDATE products SET description = 'Sơ mi Oxford vải hơi dày, một túi ngực, đứng dáng khi sơ vin. Vải ít nhăn hơn poplin, ủi nhanh là mặc được.', material = '100% cotton Oxford' WHERE id = 5 AND description LIKE '%của Fashion Chain.%';
UPDATE products SET description = 'Cổ tàu thấp, thân áo rộng vừa. Linen nhăn tự nhiên khi mặc, đó là nét của vải chứ không phải lỗi.', material = 'Linen pha cotton' WHERE id = 6 AND description LIKE '%của Fashion Chain.%';
UPDATE products SET description = 'Vải flannel chải nhẹ, sờ hơi xù và ấm hơn sơ mi thường. Mở cúc khoác ngoài áo thun cũng đẹp.', material = '100% cotton flannel' WHERE id = 7 AND description LIKE '%của Fashion Chain.%';
UPDATE products SET description = 'Áo rũ nhẹ, bề mặt bóng vừa phải, mặc mát. Nên giặt tay hoặc cho vào túi giặt để vải không bị xước.', material = 'Lụa pha viscose' WHERE id = 8 AND description LIKE '%của Fashion Chain.%';
UPDATE products SET description = 'Dáng ôm từ đùi xuống ống, vải co giãn nhẹ nên ngồi lâu vẫn dễ chịu. Bắp chân to thì bạn nên thử dáng Straight.', material = '98% cotton, 2% elastane' WHERE id = 9 AND description LIKE '%của Fashion Chain.%';
UPDATE products SET description = 'Ống thẳng từ gối xuống gấu, không ôm bắp chân. Dáng này dễ mặc nhất nếu bạn chưa biết chọn quần jeans nào.', material = '98% cotton, 2% elastane' WHERE id = 10 AND description LIKE '%của Fashion Chain.%';
UPDATE products SET description = 'Ống rộng từ đùi xuống tận gấu. Đi cùng áo ngắn hoặc sơ vin để người trông cao hơn.', material = '100% cotton denim' WHERE id = 11 AND description LIKE '%của Fashion Chain.%';
UPDATE products SET description = 'Rách sẵn ở gối, phía sau để nguyên. Lộn trái khi giặt và tránh giặt máy mạnh kẻo vết rách rộng thêm.', material = '98% cotton, 2% elastane' WHERE id = 12 AND description LIKE '%của Fashion Chain.%';
UPDATE products SET description = 'Quần chinos ống đứng, cạp vừa, có nếp gấp nhẹ. Mặc với sơ mi Oxford là đủ lịch sự cho phần lớn văn phòng.', material = '98% cotton, 2% elastane' WHERE id = 13 AND description LIKE '%của Fashion Chain.%';
UPDATE products SET description = 'Cạp chun có dây rút, gấu bo. Nhìn vẫn ra quần kaki nhưng mặc thoải mái gần như quần nỉ.', material = 'Cotton pha elastane' WHERE id = 14 AND description LIKE '%của Fashion Chain.%';
UPDATE products SET description = 'Dài trên gối, hai túi chéo và một túi sau. Vải dày vừa nên không bị nhăn nhiều khi ngồi.', material = '98% cotton, 2% elastane' WHERE id = 15 AND description LIKE '%của Fashion Chain.%';
UPDATE products SET description = 'Cạp cao, ống suông rộng đều xuống gấu. Quần khá dài, bạn mang giày bệt thì nên lên gấu.', material = '98% cotton, 2% elastane' WHERE id = 16 AND description LIKE '%của Fashion Chain.%';
UPDATE products SET description = 'Đầm hoa nhí trễ vai, ngực nhún chun, chân váy xếp tầng xòe nhẹ. Mặc riêng ngày nắng, trời lạnh thì khoác thêm áo jeans.', material = 'Viscose in hoa' WHERE id = 17 AND description LIKE '%của Fashion Chain.%';
UPDATE products SET description = 'Đầm sát nách cổ tròn, dài trên gối, đường ráp dọc thân cho dáng gọn. Thêm blazer là đi họp được.', material = 'Polyester pha viscose' WHERE id = 18 AND description LIKE '%của Fashion Chain.%';
UPDATE products SET description = 'Chân váy chữ A cạp chun cao, xếp ly phồng nhẹ và túm ở gấu. Mặc với áo thun hay sơ mi đều hợp.', material = 'Polyester pha viscose' WHERE id = 19 AND description LIKE '%của Fashion Chain.%';
UPDATE products SET description = 'Đầm dài gần mắt cá, vải nhẹ, dễ gấp gọn trong vali. Màu trắng hơi mỏng, bạn nên mặc váy lót bên trong.', material = 'Viscose pha linen' WHERE id = 20 AND description LIKE '%của Fashion Chain.%';
UPDATE products SET description = 'Cổ, tay và gấu bo chun, khóa kéo trước. Lớp lót mỏng nên hợp trời se lạnh hơn là rét đậm.', material = 'Vỏ và lót polyester' WHERE id = 21 AND description LIKE '%của Fashion Chain.%';
UPDATE products SET description = 'Áo khoác denim dáng ngắn, cúc kim loại, hai túi ngực. Vải cứng lúc mới mua và mềm dần sau vài lần giặt.', material = '100% cotton denim' WHERE id = 22 AND description LIKE '%của Fashion Chain.%';
UPDATE products SET description = 'Lớp ngoài cản gió, lớp lót lưới bên trong. Áo đỡ được mưa nhỏ, còn mưa to thì vẫn cần áo mưa.', material = 'Vỏ polyester, lót lưới' WHERE id = 23 AND description LIKE '%của Fashion Chain.%';
UPDATE products SET description = 'Blazer một hàng cúc, vai ít đệm nên mặc với quần jeans vẫn hợp. Thích khoác ngoài áo len thì bạn tăng một size.', material = 'Polyester pha viscose, có lót' WHERE id = 24 AND description LIKE '%của Fashion Chain.%';

-- 6. Tên thương hiệu trong dữ liệu mẫu
UPDATE store_branches SET name = REPLACE(name, 'Fashion Chain', 'NẾP'), email = REPLACE(email, '@fashionchain.vn', '@nep.example') WHERE id <= 3;
UPDATE reviews SET admin_reply = 'Cảm ơn chị Ngọc Anh. Áo cotton giặt nước lạnh sẽ giữ phom lâu hơn chị nhé.' WHERE id = 1 AND admin_reply LIKE '%Fashion Chain%';
UPDATE vouchers SET name = 'Giảm 10% cho đơn từ 300.000 ₫', description = 'Giảm tối đa 100.000 ₫' WHERE id = 1 AND code = 'WELCOME10';
UPDATE vouchers SET name = 'Giảm 50.000 ₫ cho đơn từ 500.000 ₫', description = 'Dùng được cho mọi sản phẩm' WHERE id = 2 AND code = 'FASHION50K';
UPDATE vouchers SET name = 'Giảm 15% áo khoác', description = 'Đơn từ 400.000 ₫, giảm tối đa 150.000 ₫' WHERE id = 3 AND code = 'OUTERWEAR15';
UPDATE categories SET description = 'Cổ tròn, polo, raglan và dáng rộng.' WHERE id = 1;
UPDATE categories SET description = 'Oxford, linen, flannel và lụa.' WHERE id = 2;
UPDATE categories SET description = 'Dáng ôm, ống đứng, baggy và rách gối.' WHERE id = 3;
UPDATE categories SET description = 'Chinos, jogger, short và ống suông.' WHERE id = 4;
UPDATE categories SET description = 'Đầm đi làm, đi chơi, đi biển và chân váy.' WHERE id = 5;
UPDATE categories SET description = 'Blazer, bomber, áo jeans và áo gió.' WHERE id = 6;

-- 7. Sáu đơn mẫu đã hoàn tất trả tiền khi nhận hàng nên phải ghi là đã thu tiền
UPDATE orders SET payment_status = 'PAID' WHERE id <= 6 AND code LIKE 'FC26%' AND status = 'COMPLETED' AND payment_method = 'COD' AND payment_status = 'UNPAID';
