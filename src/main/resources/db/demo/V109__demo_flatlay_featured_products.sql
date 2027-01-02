-- V109: Thêm 4 sản phẩm nổi bật 2027 chuẩn ảnh studio flatlay (không người mẫu) kèm màu sắc, size và tồn kho đủ 3 chi nhánh.

INSERT INTO products (category_id, name, slug, description, price, original_price, material, size_guide_type, featured, style, gender, image_url, active)
SELECT c.id, d.name, d.slug, d.description, d.price, d.original_price, d.material, d.guide, 1, d.style, d.gender,
       CONCAT('/images/products/', d.slug, '-', d.mau, '-1.jpg'), 1
FROM (
    SELECT 1 AS stt, 'quan-au' AS cat, 'OFFICE' AS style, 'UNISEX' AS gender, 'BOTTOM' AS guide,
           'quan-tay-ong-suong-studio-2027' AS slug, 'den' AS mau, 529000 AS price, 599000 AS original_price,
           'Quần tây ống suông thanh lịch 2027' AS name, 'Vải tuyết mưa pha viscose đứng phom' AS material,
           'Phom ống suông hiện đại, xếp ly nhẹ tôn dáng và dễ phối cùng áo sơ mi hoặc áo thun tối giản. Chống nhăn tốt cho cả ngày dài.' AS description
    UNION ALL
    SELECT 2, 'quan-jeans', 'ACTIVE', 'UNISEX', 'BOTTOM',
           'quan-jeans-straight-wash-2027', 'xanh', 589000, 659000,
           'Quần jeans ống suông xanh wash 2027', '100% Denim Cotton 13oz cao cấp',
           'Quần jeans ống đứng wash xanh cổ điển, đường may chắc chắn và phom tôn chiều cao. Phù hợp mặc đi học, đi làm sáng tạo và dạo phố.'
    UNION ALL
    SELECT 3, 'ao-so-mi', 'OFFICE', 'UNISEX', 'TOP',
           'so-mi-oxford-studio-trang-2027', 'trang', 429000, 499000,
           'Áo sơ mi Oxford trắng tinh giản 2027', '100% Cotton Oxford dệt thoáng khí',
           'Áo sơ mi Oxford phom hiện đại, cổ đứng gọn gàng, chất vải mềm mịn ít nhăn. Thiết kế tối giản dễ mặc riêng hoặc khoác ngoài áo thun.'
    UNION ALL
    SELECT 4, 'hoodie-ao-ni', 'ACTIVE', 'UNISEX', 'OUTERWEAR',
           'hoodie-boxy-xam-tieu-2027', 'xam', 549000, 629000,
           'Áo Hoodie nỉ Boxy xám tiêu 2027', 'Nỉ chân cua Cotton 380gsm dày dặn',
           'Áo hoodie dáng boxy rộng vừa vặn, mũ 2 lớp đứng phom, bo tay và bo gấu chắc chắn. Màu xám tiêu trung tính dễ phối mọi kiểu quần.'
) d
JOIN categories c ON c.slug = d.cat
WHERE NOT EXISTS (SELECT 1 FROM products p WHERE p.slug = d.slug)
ORDER BY d.stt;

-- Màu sắc cho 4 sản phẩm nổi bật 2027
INSERT INTO product_colors (product_id, color_code, display_name, hex_code, sort_order, active)
SELECT p.id, d.code, d.name, d.hex, 0, 1
FROM (
    SELECT 'quan-tay-ong-suong-studio-2027' AS slug, 'den' AS code, 'Đen' AS name, '#1C1C1C' AS hex
    UNION ALL SELECT 'quan-jeans-straight-wash-2027', 'xanh', 'Xanh wash', '#4B749F'
    UNION ALL SELECT 'so-mi-oxford-studio-trang-2027', 'trang', 'Trắng', '#F7F7F5'
    UNION ALL SELECT 'hoodie-boxy-xam-tieu-2027', 'xam', 'Xám tiêu', '#7D828A'
) d
JOIN products p ON p.slug = d.slug
WHERE NOT EXISTS (SELECT 1 FROM product_colors pc WHERE pc.product_id = p.id AND pc.color_code = d.code);

-- Ảnh sản phẩm
INSERT INTO product_images (product_id, product_color_id, color, image_url, public_id, sort_order, is_primary, active)
SELECT p.id, pc.id, pc.display_name, p.image_url, CONCAT('demo-v109:', p.slug), 0, 1, 1
FROM products p
JOIN product_colors pc ON pc.product_id = p.id
WHERE p.slug IN (
    'quan-tay-ong-suong-studio-2027',
    'quan-jeans-straight-wash-2027',
    'so-mi-oxford-studio-trang-2027',
    'hoodie-boxy-xam-tieu-2027'
)
AND NOT EXISTS (SELECT 1 FROM product_images pi WHERE pi.product_id = p.id);

-- Biến thể size (Áo: S/M/L/XL, Quần: 29/30/31/32)
INSERT INTO product_variants (product_id, sku, color, size, product_color_id)
SELECT p.id, CONCAT('P', p.id, '-', UPPER(pc.color_code), '-', s.size), pc.display_name, s.size, pc.id
FROM products p
JOIN product_colors pc ON pc.product_id = p.id
JOIN (
    SELECT 1 AS stt, 'TOP' AS guide, 'S' AS size
    UNION ALL SELECT 2, 'TOP', 'M' UNION ALL SELECT 3, 'TOP', 'L' UNION ALL SELECT 4, 'TOP', 'XL'
    UNION ALL SELECT 1, 'OUTERWEAR', 'S' UNION ALL SELECT 2, 'OUTERWEAR', 'M' UNION ALL SELECT 3, 'OUTERWEAR', 'L' UNION ALL SELECT 4, 'OUTERWEAR', 'XL'
    UNION ALL SELECT 1, 'BOTTOM', '29' UNION ALL SELECT 2, 'BOTTOM', '30' UNION ALL SELECT 3, 'BOTTOM', '31' UNION ALL SELECT 4, 'BOTTOM', '32'
) s ON s.guide = p.size_guide_type
WHERE p.slug IN (
    'quan-tay-ong-suong-studio-2027',
    'quan-jeans-straight-wash-2027',
    'so-mi-oxford-studio-trang-2027',
    'hoodie-boxy-xam-tieu-2027'
)
AND NOT EXISTS (SELECT 1 FROM product_variants v WHERE v.product_id = p.id)
ORDER BY p.id, s.stt;

-- Tồn kho đầy đủ cho 3 chi nhánh (Hà Nội, Đà Nẵng, TP.HCM)
INSERT INTO branch_inventory (branch_id, variant_id, quantity)
SELECT b.id, v.id, 15
FROM product_variants v
JOIN products p ON p.id = v.product_id
CROSS JOIN store_branches b
WHERE p.slug IN (
    'quan-tay-ong-suong-studio-2027',
    'quan-jeans-straight-wash-2027',
    'so-mi-oxford-studio-trang-2027',
    'hoodie-boxy-xam-tieu-2027'
)
AND NOT EXISTS (SELECT 1 FROM branch_inventory bi WHERE bi.branch_id = b.id AND bi.variant_id = v.id);
