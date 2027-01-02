-- V102: Phân loại sẵn Nam / Nữ / Unisex cho dữ liệu sản phẩm demo.
UPDATE products
SET gender = 'FEMALE'
WHERE lower(name) LIKE '%nữ%'
   OR lower(name) LIKE '%váy%'
   OR lower(name) LIKE '%đầm%'
   OR lower(name) LIKE '%cardigan%'
   OR lower(name) LIKE '%croptop%'
   OR lower(slug) LIKE '%-nu%'
   OR lower(slug) LIKE '%vay%'
   OR lower(slug) LIKE '%dam%';

UPDATE products
SET gender = 'MALE'
WHERE gender = 'UNISEX'
  AND (lower(name) LIKE '%nam%'
    OR lower(name) LIKE '%polo%'
    OR lower(name) LIKE '%kaki%'
    OR lower(name) LIKE '%chinos%'
    OR lower(name) LIKE '%jogger%'
    OR lower(name) LIKE '%quần âu%'
    OR lower(name) LIKE '%oxford%'
    OR lower(name) LIKE '%bomber%'
    OR lower(slug) LIKE '%-nam%');
