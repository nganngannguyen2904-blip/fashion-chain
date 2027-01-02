-- V105: Khôi phục đầy đủ bộ ảnh thật theo từng màu sắc cho toàn bộ 64 sản phẩm (bị V103 ghi đè bằng ảnh flatlay chung).
-- Mọi màu của mỗi sản phẩm đều có bộ ảnh riêng (2-4 ảnh/màu) gắn đúng product_color_id, không dùng chung 1 ảnh cho tất cả màu.

-- 1. Xóa các bản ghi ảnh flatlay chung (product_color_id IS NULL) do V103 chèn vào
DELETE FROM product_images WHERE image_url LIKE '/images/products/flatlay/%';

-- 2. Khôi phục ảnh đại diện chính của 24 sản phẩm đầu (id 1..24) theo đúng màu mặc định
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

-- 3. Khôi phục bộ ảnh theo từng màu cho sản phẩm 1..24 (chỉ chèn nếu chưa tồn tại)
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
) d ON pc.product_id = d.pid AND pc.color_code = d.code
WHERE NOT EXISTS (
    SELECT 1 FROM product_images pi
    WHERE pi.product_id = pc.product_id AND pi.product_color_id = pc.id AND pi.image_url = d.image_url
);

-- 4. Khôi phục ảnh đại diện & bộ ảnh theo màu cho 40 sản phẩm từ V101 (id > 24 bị V103 đổi sang /flatlay/)
UPDATE products p
SET image_url = (
    SELECT CONCAT('/images/products/', p.slug, '-', pc.color_code, '-1.jpg')
    FROM product_colors pc
    WHERE pc.product_id = p.id
    ORDER BY pc.sort_order ASC, pc.id ASC
    LIMIT 1
)
WHERE p.id > 24 AND p.image_url LIKE '/images/products/flatlay/%';

INSERT INTO product_images (product_id, product_color_id, color, image_url, public_id, sort_order, is_primary, active)
SELECT p.id, pc.id, pc.display_name,
       CONCAT('/images/products/', p.slug, '-', pc.color_code, '-', n.stt, '.jpg'),
       CONCAT('demo-v101:', p.slug, '-', pc.color_code, '-', n.stt),
       n.stt - 1,
       CASE WHEN n.stt = 1 THEN 1 ELSE 0 END,
       1
FROM products p
JOIN product_colors pc ON pc.product_id = p.id
JOIN (SELECT 1 AS stt UNION ALL SELECT 2 UNION ALL SELECT 3) n
  ON n.stt <= CASE WHEN p.slug = 'ao-khoac-trench-coat' THEN 3 ELSE 2 END
WHERE p.id > 24
  AND NOT EXISTS (
      SELECT 1 FROM product_images i
      WHERE i.product_id = p.id AND i.product_color_id = pc.id
        AND i.image_url = CONCAT('/images/products/', p.slug, '-', pc.color_code, '-', n.stt, '.jpg')
  );
