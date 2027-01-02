-- V103: Gắn ảnh phẳng đúng từng loại sản phẩm (CHỈ áp dụng cho đúng loại trang phục khớp tên,
-- KHÔNG gán nhầm áo cổ lọ cho chân váy/váy đầm/phụ kiện).

-- 1. Áo thun / Polo -> ảnh phẳng áo thun mặt trước + mặt sau
UPDATE products SET image_url = '/images/products/flatlay/teelab-tee-front.webp'
WHERE lower(name) LIKE '%áo thun%' OR lower(name) LIKE '%polo%';

-- 2. Áo sơ mi -> ảnh phẳng sơ mi trắng
UPDATE products SET image_url = '/images/products/flatlay/shirt-ivory.jpg'
WHERE lower(name) LIKE '%sơ mi%';

-- 3. Áo khoác Denim / Áo khoác -> ảnh phẳng áo khoác Denim mặt trước + mặt sau
UPDATE products SET image_url = '/images/products/flatlay/denim-jacket-front.png'
WHERE (lower(name) LIKE '%áo khoác%' OR lower(name) LIKE '%jacket%' OR lower(name) LIKE '%denim%')
  AND lower(name) NOT LIKE '%bomber%';

-- 4. Áo khoác Bomber -> ảnh phẳng bomber
UPDATE products SET image_url = '/images/products/flatlay/bomber-olive.jpg'
WHERE lower(name) LIKE '%bomber%';

-- 5. Vest / Blazer -> ảnh phẳng blazer
UPDATE products SET image_url = '/images/products/flatlay/blazer-sand.jpg'
WHERE lower(name) LIKE '%blazer%' OR lower(name) LIKE '%vest%';

-- 6. CHỈ Áo len / cổ lọ -> ảnh phẳng áo len cổ lọ (KHÔNG đụng vào váy/đầm/chân váy!)
UPDATE products SET image_url = '/images/products/flatlay/knit-burgundy.jpg'
WHERE lower(name) LIKE '%áo len%' OR lower(name) LIKE '%cổ lọ%';

-- 7. Quần jeans -> ảnh phẳng quần jeans xanh
UPDATE products SET image_url = '/images/products/flatlay/jeans-blue.jpg'
WHERE lower(name) LIKE '%jeans%' OR lower(name) LIKE '%jean%';

-- 8. Quần tây / Quần âu / Quần kaki dài (KHÔNG đụng vào quần short!)
UPDATE products SET image_url = '/images/products/flatlay/trousers-black.jpg'
WHERE (lower(name) LIKE '%quần tây%' OR lower(name) LIKE '%quần âu%' OR lower(name) LIKE '%quần kaki%')
  AND lower(name) NOT LIKE '%short%';

-- 9. Chỉ thay thế product_images cho các sản phẩm đã chuyển sang ảnh phẳng /flatlay/
-- (Chân váy, Váy đầm, Quần short, Phụ kiện giữ nguyên ảnh đúng tên sản phẩm của chúng!)
DELETE FROM product_images
WHERE product_id IN (SELECT id FROM products WHERE image_url LIKE '/images/products/flatlay/%');

-- Ảnh mặt trước cho các sản phẩm flatlay
INSERT INTO product_images (product_id, image_url, is_primary, sort_order, active)
SELECT id, image_url, 1, 0, 1
FROM products
WHERE image_url LIKE '/images/products/flatlay/%';

-- Ảnh mặt sau thật cho Áo khoác Denim
INSERT INTO product_images (product_id, image_url, is_primary, sort_order, active)
SELECT id, '/images/products/flatlay/denim-jacket-back.png', 0, 1, 1
FROM products
WHERE image_url = '/images/products/flatlay/denim-jacket-front.png';

-- Ảnh mặt sau thật cho Áo thun / Polo
INSERT INTO product_images (product_id, image_url, is_primary, sort_order, active)
SELECT id, '/images/products/flatlay/teelab-tee-back.webp', 0, 1, 1
FROM products
WHERE image_url = '/images/products/flatlay/teelab-tee-front.webp';
