-- V110: Bổ sung ảnh mặt sau chuẩn studio flatlay cho 3 sản phẩm nổi bật 2027 để rê chuột lật mặt trước/sau.
INSERT INTO product_images (product_id, product_color_id, color, image_url, public_id, sort_order, is_primary, active)
SELECT p.id, pc.id, pc.display_name, d.back_url, CONCAT('demo-v110:', p.slug, '-back'), 1, 0, 1
FROM (
    SELECT 'hoodie-boxy-xam-tieu-2027' AS slug, '/images/products/hoodie-boxy-xam-tieu-2027-xam-2.jpg' AS back_url
    UNION ALL SELECT 'so-mi-oxford-studio-trang-2027', '/images/products/so-mi-oxford-studio-trang-2027-trang-2.jpg'
    UNION ALL SELECT 'quan-jeans-straight-wash-2027', '/images/products/quan-jeans-straight-wash-2027-xanh-2.jpg'
) d
JOIN products p ON p.slug = d.slug
JOIN product_colors pc ON pc.product_id = p.id
WHERE NOT EXISTS (
    SELECT 1 FROM product_images pi WHERE pi.product_id = p.id AND pi.sort_order = 1
);
