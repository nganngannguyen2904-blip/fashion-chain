-- 40 sản phẩm mẫu thêm, 5 danh mục mới và phong cách cho 24 sản phẩm cũ.
-- Profile demo tự nạp. Với MySQL: chạy ứng dụng một lần (Flyway tạo cột style ở V7), rồi nạp tay file này sau V100 (xem README).
-- File chỉ thêm, không xóa. Chạy lại nhiều lần không sinh dữ liệu trùng, không đụng sản phẩm bạn tự tạo.
-- Quy ước: slug = tên file ảnh, ảnh nằm ở /images/products/<slug>-<mã màu>-<số>.jpg. Thêm sản phẩm: thêm một dòng ở mục 3 và mục 4.

-- 1. Danh mục
INSERT INTO categories (name, slug, description)
SELECT d.name, d.slug, d.description
FROM (
    SELECT 1 AS stt, 'Vest và blazer' AS name, 'vest-blazer' AS slug, 'Blazer nữ, áo vest nam, mặc đi làm hay đi tiệc.' AS description
    UNION ALL SELECT 2, 'Hoodie và áo nỉ', 'hoodie-ao-ni', 'Nỉ bông có mũ, dáng rộng.'
    UNION ALL SELECT 3, 'Quần âu', 'quan-au', 'Quần tây ống côn, ống đứng và ống suông.'
    UNION ALL SELECT 4, 'Chân váy', 'chan-vay', 'Bút chì, xếp ly, chữ A và dáng midi.'
    UNION ALL SELECT 5, 'Phụ kiện', 'phu-kien', 'Túi vải và khăn len.'
) d
WHERE NOT EXISTS (SELECT 1 FROM categories c WHERE c.slug = d.slug)
ORDER BY d.stt;

UPDATE categories SET name = 'Áo thun và polo' WHERE id = 1 AND name = 'Áo thun';
UPDATE categories SET description = 'Đầm đi làm, đi chơi và đi biển.' WHERE id = 5 AND slug = 'vay-dam';
UPDATE categories SET description = 'Bomber, áo jeans, áo gió, trench và cardigan.' WHERE id = 6 AND slug = 'ao-khoac';

-- 2. Sản phẩm cũ: phong cách, danh mục, tên và mô tả khớp với ảnh mới
UPDATE products SET style = 'OFFICE' WHERE slug IN ('so-mi-oxford-dai-tay', 'so-mi-linen-co-tau', 'so-mi-lua-nu', 'quan-kaki-chinos', 'quan-kaki-ong-suong', 'dam-suong-cong-so', 'ao-blazer-basic');
UPDATE products SET style = 'ACTIVE' WHERE slug IN ('ao-thun-oversize-graphic', 'ao-thun-raglan-the-thao', 'so-mi-ke-caro-flannel', 'quan-jeans-slim-fit', 'quan-jeans-straight', 'quan-jeans-baggy', 'quan-jeans-rach-goi', 'quan-kaki-jogger', 'quan-short-kaki', 'ao-khoac-bomber', 'ao-khoac-jeans', 'ao-khoac-gio-2-lop');
UPDATE products SET style = 'DRESS' WHERE slug IN ('dam-hoa-vintage', 'chan-vay-chu-a', 'dam-maxi-di-bien');
UPDATE products SET category_id = (SELECT id FROM categories WHERE slug = 'vest-blazer') WHERE slug = 'ao-blazer-basic' AND category_id = 6;
UPDATE products SET category_id = (SELECT id FROM categories WHERE slug = 'chan-vay') WHERE slug = 'chan-vay-chu-a' AND category_id = 5;

UPDATE products SET name = 'Áo thun cotton cổ tròn' WHERE name = 'Áo thun Basic Cotton';
UPDATE products SET name = 'Áo thun rộng in hình' WHERE name = 'Áo thun Oversize Graphic';
UPDATE products SET name = 'Áo polo vải pique' WHERE name = 'Áo thun Polo Pique';
UPDATE products SET name = 'Áo thun tay raglan' WHERE name = 'Áo thun Raglan Thể thao';
UPDATE products SET name = 'Sơ mi Oxford dài tay' WHERE name = 'Sơ mi Oxford Dài tay';
UPDATE products SET name = 'Sơ mi linen cổ tàu' WHERE name = 'Sơ mi Linen Cổ tàu';
UPDATE products SET name = 'Sơ mi flannel kẻ caro' WHERE name = 'Sơ mi Kẻ caro Flannel';
UPDATE products SET name = 'Sơ mi lụa nữ' WHERE name = 'Sơ mi Lụa Nữ';
UPDATE products SET name = 'Quần jeans dáng ôm' WHERE name = 'Quần jeans Slim Fit';
UPDATE products SET name = 'Quần jeans ống đứng' WHERE name = 'Quần jeans Straight';
UPDATE products SET name = 'Quần jeans baggy' WHERE name = 'Quần jeans Baggy';
UPDATE products SET name = 'Quần jeans rách gối' WHERE name = 'Quần jeans Rách gối';
UPDATE products SET name = 'Quần chinos kaki' WHERE name = 'Quần kaki Chinos';
UPDATE products SET name = 'Quần jogger kaki' WHERE name = 'Quần kaki Jogger';
UPDATE products SET name = 'Quần short kaki' WHERE name = 'Quần short Kaki';
UPDATE products SET name = 'Quần kaki ống suông' WHERE name = 'Quần kaki Ống suông';
UPDATE products SET name = 'Đầm hoa tay dài' WHERE name = 'Đầm hoa Vintage';
UPDATE products SET name = 'Đầm suông công sở' WHERE name = 'Đầm suông Công sở';
UPDATE products SET name = 'Chân váy chữ A xếp ly' WHERE name = 'Chân váy Chữ A';
UPDATE products SET name = 'Đầm maxi đi biển' WHERE name = 'Đầm Maxi Đi biển';
UPDATE products SET name = 'Áo khoác bomber' WHERE name = 'Áo khoác Bomber';
UPDATE products SET name = 'Áo khoác jeans' WHERE name = 'Áo khoác Jeans';
UPDATE products SET name = 'Áo khoác gió 2 lớp' WHERE name = 'Áo khoác Gió 2 lớp';
UPDATE products SET name = 'Blazer nữ một hàng cúc' WHERE name = 'Áo Blazer Basic';

UPDATE products SET description = 'Đầm in hoa tay dài, cổ cao, thân suông nên mặc không bó. Đi làm được, đi ăn tối cũng được.' WHERE slug = 'dam-hoa-vintage' AND description LIKE 'Đầm hoa nhí trễ vai%';
UPDATE products SET description = 'Đầm suông cổ đứng, tay dài bo cổ tay, dài quá gối. Hai túi bên để vừa điện thoại.', material = 'Linen pha viscose' WHERE slug = 'dam-suong-cong-so' AND description LIKE 'Đầm sát nách%';
UPDATE products SET description = 'Cạp vừa, xếp ly nhỏ chạy dọc thân, dài qua gối. Sơ vin với áo thun trơn hay sơ mi đều gọn.' WHERE slug = 'chan-vay-chu-a' AND description LIKE 'Chân váy chữ A cạp chun cao%';

-- 2b. Database đã nạp bản cũ: đổi "Chân váy midi" thành quần culottes cho đúng ảnh (size S, M, L cũ giữ nguyên)
UPDATE product_images SET image_url = REPLACE(image_url, 'chan-vay-midi', 'quan-au-culottes'), public_id = REPLACE(public_id, 'chan-vay-midi', 'quan-au-culottes') WHERE public_id LIKE 'demo-v101:chan-vay-midi-%';
UPDATE products SET category_id = (SELECT id FROM categories WHERE slug = 'quan-au'), style = 'OFFICE', name = 'Quần culottes ống rộng', material = 'Polyester pha viscose',
       description = 'Ống rộng, dài giữa bắp chân, cạp cao cài cúc. Nhìn xa giống chân váy nhưng là quần, đi xe máy thoải mái.',
       image_url = '/images/products/quan-au-culottes-xanh-navy-1.jpg', slug = 'quan-au-culottes'
WHERE slug = 'chan-vay-midi' AND image_url LIKE '/images/products/chan-vay-midi-%';

-- 3. Sản phẩm mới. mau = mã màu mặc định (ảnh đại diện). Dòng dưới cùng hiện trước ở "Hàng mới về"
INSERT INTO products (category_id, name, slug, description, price, original_price, material, size_guide_type, featured, style, image_url, active)
SELECT c.id, d.name, d.slug, d.description, d.price, d.gia_goc, d.material, d.guide, d.featured, d.style,
       CONCAT('/images/products/', d.slug, '-', d.mau, '-1.jpg'), 1
FROM (
    SELECT 1 AS stt, 'ao-thun' AS cat, 'ACTIVE' AS style, 'TOP' AS guide, 'ao-thun-oversize-tron' AS slug, 'trang' AS mau, 249000 AS price, 299000 AS gia_goc, 0 AS featured,
           'Áo thun trơn dáng rộng' AS name, '100% cotton 230gsm' AS material,
           'Không hình in, tay gần tới khuỷu, thân dài che hông. Muốn mặc gọn hơn thì bạn lùi một size.' AS description
    UNION ALL SELECT 2, 'ao-so-mi', 'OFFICE', 'TOP', 'ao-so-mi-nam-cong-so', 'trang', 419000, NULL, 0, 'Sơ mi nam cổ cài cúc', 'Cotton pha polyester', 'Thân ôm vừa, vạt đủ dài để sơ vin cả ngày không tuột. Vải pha nên phơi khô là gần như phẳng.'
    UNION ALL SELECT 3, 'quan-jeans', 'ACTIVE', 'BOTTOM', 'quan-jeans-nam-regular', 'xanh-dam', 559000, NULL, 0, 'Quần jeans nam dáng vừa', '99% cotton, 1% elastane', 'Rộng hơn dáng ôm một chút ở đùi, ống thu nhẹ xuống cổ chân. Ngồi xe máy lâu không bị cấn.'
    UNION ALL SELECT 4, 'quan-kaki', 'ACTIVE', 'BOTTOM', 'quan-kaki-tui-hop', 'reu', 489000, NULL, 0, 'Quần túi hộp', '100% cotton twill', 'Hai túi hộp hai bên đùi, nắp cài cúc. Vải dày, mới mặc hơi cứng, giặt vài lần thì mềm.'
    UNION ALL SELECT 5, 'phu-kien', 'BASIC', 'ACCESSORY', 'phu-kien-khan-len', 'nau', 229000, NULL, 0, 'Khăn len đan móc', 'Len acrylic', 'Khăn đan mũi thưa, bản to, quàng hai vòng vẫn thoải mái. Giặt tay và phơi ngang để không bị giãn.'
    UNION ALL SELECT 6, 'ao-so-mi', 'ACTIVE', 'TOP', 'ao-so-mi-coc-tay', 'den', 349000, NULL, 0, 'Sơ mi cộc tay cúc gỗ', 'Viscose pha linen', 'Áo ngắn tay, cúc màu gỗ, vạt ngang nên thả ngoài quần là đẹp. Vải mềm, mặc mùa hè không bí.'
    UNION ALL SELECT 7, 'hoodie-ao-ni', 'ACTIVE', 'OUTERWEAR', 'hoodie-basic', 'trang', 479000, 559000, 0, 'Hoodie trơn túi trước', 'Nỉ bông cotton pha polyester', 'Nỉ bông dày vừa, mũ hai lớp, túi trước đút được cả hai tay. Màu trắng nên giặt riêng.'
    UNION ALL SELECT 8, 'ao-khoac', 'BASIC', 'OUTERWEAR', 'ao-khoac-cardigan-len', 'xanh-la', 459000, NULL, 0, 'Cardigan len vặn thừng', 'Len cotton pha acrylic', 'Cổ tròn, cài cúc trước, dài ngang hông. Mặc riêng như áo len hoặc khoác ngoài đầm khi ngồi phòng lạnh.'
    UNION ALL SELECT 9, 'vest-blazer', 'OFFICE', 'OUTERWEAR', 'vest-blazer-nam-dang-thuong', 'xanh-navy', 1090000, NULL, 0, 'Blazer nam kiểu thường ngày', 'Cotton pha polyester', 'Không cần cà vạt. Khoác ngoài áo thun trơn là đủ lịch sự để đi gặp khách hay ăn tối.'
    UNION ALL SELECT 10, 'quan-au', 'OFFICE', 'BOTTOM', 'quan-au-nam-ong-con', 'den', 529000, NULL, 0, 'Quần tây nam ống côn', 'Polyester pha viscose, co giãn nhẹ', 'Ống thu dần, dài tới mắt cá, hợp giày lười. Vải co giãn nhẹ nên ngồi họp lâu vẫn dễ chịu.'
    UNION ALL SELECT 11, 'chan-vay', 'OFFICE', 'DRESS', 'chan-vay-but-chi', 'den', 389000, NULL, 0, 'Chân váy bút chì', 'Polyester pha viscose, co giãn nhẹ', 'Dài ngang gối, ôm vừa, có xẻ sau để bước đi thoải mái. Mặc với sơ mi hay áo len mỏng đều được.'
    UNION ALL SELECT 12, 'vay-dam', 'DRESS', 'DRESS', 'vay-dam-hoa-nhi', 'hong', 589000, NULL, 0, 'Đầm hoa nhí tay lỡ', 'Viscose in hoa', 'Tay lỡ, cài cúc phía trước, váy dài quá gối. Vải rũ và nhẹ, ngồi lâu có thể nhăn, là hơi nước là phẳng.'
    UNION ALL SELECT 13, 'quan-kaki', 'BASIC', 'BOTTOM', 'quan-kaki-cap-chun', 'be', 369000, 429000, 0, 'Quần cạp chun dây rút', 'Viscose pha linen', 'Cạp chun có dây rút, ống lửng trên mắt cá. Mặc nhà hay chạy ra quán cà phê đều hợp.'
    UNION ALL SELECT 14, 'ao-so-mi', 'ACTIVE', 'TOP', 'ao-so-mi-co-cuba', 'be', 399000, NULL, 0, 'Sơ mi cổ Cuba', 'Linen pha cotton', 'Cổ bẻ mở, tay ngắn, thân rộng. Mặc mở cúc ngoài áo thun hoặc cài kín đều đẹp.'
    UNION ALL SELECT 15, 'vest-blazer', 'OFFICE', 'OUTERWEAR', 'vest-blazer-nam-co-dien', 'xam', 1390000, NULL, 0, 'Vest nam vải kẻ mờ', 'Len pha polyester, có lót', 'Dáng cổ điển, vai có đệm, thân đủ rộng để cài cúc khi ngồi. Mặc với cà vạt sẫm màu là đẹp.'
    UNION ALL SELECT 16, 'hoodie-ao-ni', 'ACTIVE', 'OUTERWEAR', 'hoodie-in-lung', 'nau', 499000, NULL, 0, 'Hoodie in chữ sau lưng', 'Nỉ da cá cotton', 'Mặt trước trơn, chữ in dọc sau lưng. Nỉ da cá không lót lông nên mặc được cả lúc trời chỉ hơi se.'
    UNION ALL SELECT 17, 'chan-vay', 'DRESS', 'DRESS', 'chan-vay-ke-cai-nut', 'xam', 429000, NULL, 0, 'Chân váy kẻ cài cúc', 'Polyester pha len', 'Vải kẻ ô, hàng cúc chạy dọc phía trước, dài qua gối. Vải dày dặn, hợp đi cùng bốt.'
    UNION ALL SELECT 18, 'quan-au', 'OFFICE', 'BOTTOM', 'quan-au-nu-xep-ly', 'xam', 549000, NULL, 0, 'Quần âu nữ xếp ly', 'Polyester pha len', 'Cạp cao, hai ly trước nên phần hông thoải mái. Vải dày, ấm, hợp mùa lạnh hơn mùa hè.'
    UNION ALL SELECT 19, 'vay-dam', 'DRESS', 'DRESS', 'vay-dam-satin-tay-phong', 'xanh-ngoc', 749000, 890000, 0, 'Đầm satin tay phồng', 'Satin polyester', 'Dài quá gối, tay phồng bo cổ tay, khóa kéo sau lưng. Satin dễ xước nên cho vào túi giặt.'
    UNION ALL SELECT 20, 'ao-thun', 'BASIC', 'TOP', 'ao-thun-polo-cotton', 'trang', 339000, NULL, 0, 'Áo polo cotton dáng rộng', '100% cotton', 'Thân rộng, vai trễ nhẹ, có tới size XL. Cổ bẻ giữ phom sau khi giặt nếu bạn phơi bằng móc.'
    UNION ALL SELECT 21, 'quan-jeans', 'ACTIVE', 'BOTTOM', 'quan-jeans-ong-dung-cap-cao', 'xanh-nhat', 579000, NULL, 0, 'Quần jeans nữ cạp cao', '99% cotton, 1% elastane', 'Cạp cao trên rốn, ống đứng dài tới mắt cá. Sơ vin áo thun trắng là xong một bộ.'
    UNION ALL SELECT 22, 'vay-dam', 'DRESS', 'DRESS', 'vay-dam-maxi-cham-bi', 'den', 699000, NULL, 0, 'Đầm maxi chấm bi', 'Viscose', 'Dài tới mắt cá, tay lỡ, nền đen chấm trắng to. Vải nhẹ, đi bộ cả ngày không nóng.'
    UNION ALL SELECT 23, 'ao-so-mi', 'OFFICE', 'TOP', 'ao-so-mi-linen-ke-soc', 'xanh', 459000, NULL, 0, 'Sơ mi linen kẻ sọc', '100% linen', 'Sọc dọc xanh trắng, dáng rộng, vạt dài. Linen sẽ nhăn khi ngồi, bạn thích phẳng phiu thì chọn vải Oxford.'
    UNION ALL SELECT 24, 'vest-blazer', 'OFFICE', 'OUTERWEAR', 'vest-blazer-nu-mot-cuc', 'xanh-navy', 990000, 1190000, 0, 'Blazer nữ một cúc', 'Polyester pha viscose, có lót', 'Một cúc ở eo, ve áo nhọn, vải dệt sọc chìm. Bên trong mặc áo lụa trắng là hợp nhất.'
    UNION ALL SELECT 25, 'quan-au', 'OFFICE', 'BOTTOM', 'quan-au-nu-ong-suong', 'den', 469000, NULL, 0, 'Quần âu nữ ống suông', 'Polyester pha viscose', 'Ống suông rộng, dài chạm giày. Áo rộng hay áo sơ vin đều đi cùng được.'
    UNION ALL SELECT 26, 'quan-au', 'OFFICE', 'BOTTOM', 'quan-au-culottes', 'xanh-navy', 399000, NULL, 0, 'Quần culottes ống rộng', 'Polyester pha viscose', 'Ống rộng, dài giữa bắp chân, cạp cao cài cúc. Nhìn xa giống chân váy nhưng là quần, đi xe máy thoải mái.'
    UNION ALL SELECT 27, 'vay-dam', 'OFFICE', 'DRESS', 'vay-dam-cham-bi-tay-phong', 'hong', 729000, NULL, 0, 'Đầm chấm bi tay phồng', 'Viscose pha polyester', 'Cổ tròn kín, tay dài phồng ở vai, váy ôm nhẹ dài quá gối. Hợp đi làm, đi ăn cưới.'
    UNION ALL SELECT 28, 'vest-blazer', 'OFFICE', 'OUTERWEAR', 'vest-blazer-nam-slim-fit', 'xam', 1290000, NULL, 0, 'Vest nam dáng ôm', 'Polyester pha viscose, có lót', 'Vai gọn, eo thu nhẹ, hai cúc. Bạn tập vai nhiều thì nên thử trước ở cửa hàng.'
    UNION ALL SELECT 29, 'hoodie-ao-ni', 'BASIC', 'OUTERWEAR', 'hoodie-ni-tron', 'be', 519000, NULL, 0, 'Hoodie nỉ dày', 'Nỉ bông 380gsm', 'Nỉ dày, bo tay và gấu chắc. Quần nỉ cùng màu trong ảnh chỉ để phối, không bán kèm.'
    UNION ALL SELECT 30, 'vay-dam', 'DRESS', 'DRESS', 'vay-dam-linen-tay-lo', 'xanh-la', 659000, NULL, 0, 'Đầm linen thắt eo', '100% linen', 'Dây thắt eo chỉnh được, tay lỡ rộng. Vải linen mát, càng giặt càng mềm.'
    UNION ALL SELECT 31, 'phu-kien', 'BASIC', 'ACCESSORY', 'phu-kien-tui-xach-canvas-da', 'be', 690000, NULL, 0, 'Túi canvas quai da', 'Canvas, quai da bò', 'Hai quai xách và một dây đeo chéo tháo được. Lòng túi vừa laptop 13 inch.'
    UNION ALL SELECT 32, 'chan-vay', 'DRESS', 'DRESS', 'chan-vay-xep-ly-loang-mau', 'cam', 469000, NULL, 0, 'Chân váy xếp ly loang màu', 'Voan polyester', 'Màu cam đậm ở cạp, nhạt dần xuống gấu. Ly dập sẵn nên không phải ủi.'
    UNION ALL SELECT 33, 'ao-thun', 'BASIC', 'TOP', 'ao-thun-nu-co-tron', 'den', 219000, NULL, 0, 'Áo thun nữ cổ tròn', '100% cotton 200gsm', 'Cổ tròn sát, tay ngang bắp tay, thân suông không bó. Mặc riêng hay mặc lót trong blazer đều được.'
    UNION ALL SELECT 34, 'vay-dam', 'DRESS', 'DRESS', 'vay-dam-midi-tay-dai', 'do-do', 789000, NULL, 0, 'Đầm midi tay dài', 'Voan polyester, có lót', 'Cổ tròn kín, tay dài, chân váy xếp nhẹ dài tới bắp chân. Mùa đông mặc cùng bốt cao cổ là vừa.'
    UNION ALL SELECT 35, 'phu-kien', 'BASIC', 'ACCESSORY', 'phu-kien-tui-tote-canvas', 'kem', 129000, NULL, 0, 'Túi tote canvas', '100% cotton canvas', 'Túi vải một ngăn, đựng vừa giấy A4 và laptop mỏng. Giặt máy được, lần đầu có thể co nhẹ.'
    UNION ALL SELECT 36, 'quan-au', 'OFFICE', 'BOTTOM', 'quan-au-nu-cap-cao', 'den', 559000, NULL, 0, 'Quần âu nữ cạp cao', 'Polyester pha viscose, co giãn nhẹ', 'Cạp cao ôm eo, ống rộng dần xuống gấu. Thắt lưng xích trong ảnh không bán kèm.'
    UNION ALL SELECT 37, 'ao-so-mi', 'OFFICE', 'TOP', 'ao-so-mi-nu-co-no', 'do-do', 469000, NULL, 1, 'Sơ mi nữ cổ nơ', 'Lụa polyester', 'Dải nơ liền cổ, thắt lệch hay buông đều được. Cổ kín nên đi họp không cần áo trong.'
    UNION ALL SELECT 38, 'vay-dam', 'DRESS', 'DRESS', 'vay-dam-maxi-tay-dai', 'trang', 890000, NULL, 0, 'Đầm maxi tay dài', 'Viscose pha linen, có lót', 'Tay dài, eo chiết, chân váy dài chạm mắt cá. Phần váy có lớp lót.'
    UNION ALL SELECT 39, 'ao-khoac', 'OFFICE', 'OUTERWEAR', 'ao-khoac-trench-coat', 'be', 1490000, NULL, 1, 'Áo trench coat dáng dài', 'Cotton pha polyester', 'Hai hàng cúc, có đai eo, dài qua gối. Vải cản gió và mưa bụi, mưa to thì vẫn cần ô.'
    UNION ALL SELECT 40, 'vest-blazer', 'OFFICE', 'OUTERWEAR', 'vest-blazer-nu-dang-rong', 'den', 950000, NULL, 1, 'Blazer nữ dáng rộng', 'Polyester pha viscose, có lót', 'Vai rộng, thân suông, dài qua hông. Mặc với sơ mi trắng đi làm, thay quần jeans là đi chơi.'
) d
JOIN categories c ON c.slug = d.cat
WHERE NOT EXISTS (SELECT 1 FROM products p WHERE p.slug = d.slug)
ORDER BY d.stt;

-- 4. Màu của sản phẩm mới
INSERT INTO product_colors (product_id, color_code, display_name, hex_code, sort_order, active)
SELECT p.id, d.code, h.name, h.hex, d.stt, 1
FROM (
    SELECT 'ao-thun-oversize-tron' AS slug, 'trang' AS code, 0 AS stt
    UNION ALL SELECT 'ao-thun-oversize-tron', 'xanh-nhat', 1
    UNION ALL SELECT 'ao-thun-polo-cotton', 'trang', 0
    UNION ALL SELECT 'ao-thun-polo-cotton', 'reu', 1
    UNION ALL SELECT 'ao-thun-nu-co-tron', 'den', 0
    UNION ALL SELECT 'ao-thun-nu-co-tron', 'do', 1
    UNION ALL SELECT 'ao-so-mi-nam-cong-so', 'trang', 0
    UNION ALL SELECT 'ao-so-mi-nam-cong-so', 'xanh-nhat', 1
    UNION ALL SELECT 'ao-so-mi-linen-ke-soc', 'xanh', 0
    UNION ALL SELECT 'ao-so-mi-co-cuba', 'be', 0
    UNION ALL SELECT 'ao-so-mi-co-cuba', 'reu', 1
    UNION ALL SELECT 'ao-so-mi-nu-co-no', 'do-do', 0
    UNION ALL SELECT 'ao-so-mi-coc-tay', 'den', 0
    UNION ALL SELECT 'ao-so-mi-coc-tay', 'xanh-navy', 1
    UNION ALL SELECT 'vest-blazer-nu-dang-rong', 'den', 0
    UNION ALL SELECT 'vest-blazer-nu-mot-cuc', 'xanh-navy', 0
    UNION ALL SELECT 'vest-blazer-nu-mot-cuc', 'den', 1
    UNION ALL SELECT 'vest-blazer-nam-slim-fit', 'xam', 0
    UNION ALL SELECT 'vest-blazer-nam-slim-fit', 'xanh-navy', 1
    UNION ALL SELECT 'vest-blazer-nam-co-dien', 'xam', 0
    UNION ALL SELECT 'vest-blazer-nam-dang-thuong', 'xanh-navy', 0
    UNION ALL SELECT 'hoodie-ni-tron', 'be', 0
    UNION ALL SELECT 'hoodie-ni-tron', 'xam', 1
    UNION ALL SELECT 'hoodie-basic', 'trang', 0
    UNION ALL SELECT 'hoodie-basic', 'den', 1
    UNION ALL SELECT 'hoodie-in-lung', 'nau', 0
    UNION ALL SELECT 'ao-khoac-trench-coat', 'be', 0
    UNION ALL SELECT 'ao-khoac-cardigan-len', 'xanh-la', 0
    UNION ALL SELECT 'ao-khoac-cardigan-len', 'xanh-navy', 1
    UNION ALL SELECT 'quan-jeans-ong-dung-cap-cao', 'xanh-nhat', 0
    UNION ALL SELECT 'quan-jeans-ong-dung-cap-cao', 'xam', 1
    UNION ALL SELECT 'quan-jeans-nam-regular', 'xanh-dam', 0
    UNION ALL SELECT 'quan-jeans-nam-regular', 'den', 1
    UNION ALL SELECT 'quan-kaki-tui-hop', 'reu', 0
    UNION ALL SELECT 'quan-kaki-tui-hop', 'den', 1
    UNION ALL SELECT 'quan-kaki-cap-chun', 'be', 0
    UNION ALL SELECT 'quan-kaki-cap-chun', 'nau', 1
    UNION ALL SELECT 'quan-au-nu-cap-cao', 'den', 0
    UNION ALL SELECT 'quan-au-nam-ong-con', 'den', 0
    UNION ALL SELECT 'quan-au-nu-xep-ly', 'xam', 0
    UNION ALL SELECT 'quan-au-nu-ong-suong', 'den', 0
    UNION ALL SELECT 'chan-vay-but-chi', 'den', 0
    UNION ALL SELECT 'chan-vay-xep-ly-loang-mau', 'cam', 0
    UNION ALL SELECT 'chan-vay-ke-cai-nut', 'xam', 0
    UNION ALL SELECT 'quan-au-culottes', 'xanh-navy', 0
    UNION ALL SELECT 'vay-dam-midi-tay-dai', 'do-do', 0
    UNION ALL SELECT 'vay-dam-hoa-nhi', 'hong', 0
    UNION ALL SELECT 'vay-dam-cham-bi-tay-phong', 'hong', 0
    UNION ALL SELECT 'vay-dam-maxi-cham-bi', 'den', 0
    UNION ALL SELECT 'vay-dam-maxi-tay-dai', 'trang', 0
    UNION ALL SELECT 'vay-dam-linen-tay-lo', 'xanh-la', 0
    UNION ALL SELECT 'vay-dam-satin-tay-phong', 'xanh-ngoc', 0
    UNION ALL SELECT 'phu-kien-tui-tote-canvas', 'kem', 0
    UNION ALL SELECT 'phu-kien-tui-tote-canvas', 'den', 1
    UNION ALL SELECT 'phu-kien-tui-xach-canvas-da', 'be', 0
    UNION ALL SELECT 'phu-kien-khan-len', 'nau', 0
) d
JOIN (
    SELECT 'den' AS code, 'Đen' AS name, '#1C1C1C' AS hex
    UNION ALL SELECT 'trang', 'Trắng', '#F7F7F5'
    UNION ALL SELECT 'xam', 'Xám', '#8E9299'
    UNION ALL SELECT 'do', 'Đỏ', '#B91C1C'
    UNION ALL SELECT 'do-do', 'Đỏ đô', '#6E1F2B'
    UNION ALL SELECT 'be', 'Be', '#D8C8B4'
    UNION ALL SELECT 'xanh', 'Xanh', '#3B74A8'
    UNION ALL SELECT 'xanh-navy', 'Xanh navy', '#1E2F4D'
    UNION ALL SELECT 'xanh-nhat', 'Xanh nhạt', '#8BB3D9'
    UNION ALL SELECT 'xanh-dam', 'Xanh đậm', '#1F3A5F'
    UNION ALL SELECT 'xanh-la', 'Xanh lá', '#2F6F4E'
    UNION ALL SELECT 'xanh-ngoc', 'Xanh ngọc', '#6FC3C4'
    UNION ALL SELECT 'hong', 'Hồng', '#E6A4B4'
    UNION ALL SELECT 'kem', 'Kem', '#F3EAD8'
    UNION ALL SELECT 'reu', 'Rêu', '#4A5D43'
    UNION ALL SELECT 'nau', 'Nâu', '#6F4E37'
    UNION ALL SELECT 'cam', 'Cam', '#C65D34'
) h ON h.code = d.code
JOIN products p ON p.slug = d.slug
WHERE NOT EXISTS (SELECT 1 FROM product_colors pc WHERE pc.product_id = p.id AND pc.color_code = d.code);

-- 5. Hai ảnh mỗi màu (trench có ba), ảnh số 1 là ảnh chính
INSERT INTO product_images (product_id, product_color_id, color, image_url, public_id, sort_order, is_primary, active)
SELECT p.id, pc.id, pc.display_name, CONCAT('/images/products/', p.slug, '-', pc.color_code, '-', n.stt, '.jpg'),
       CONCAT('demo-v101:', p.slug, '-', pc.color_code, '-', n.stt), n.stt - 1, CASE WHEN n.stt = 1 THEN 1 ELSE 0 END, 1
FROM products p
JOIN product_colors pc ON pc.product_id = p.id
JOIN (SELECT 1 AS stt UNION ALL SELECT 2 UNION ALL SELECT 3) n ON n.stt <= CASE WHEN p.slug = 'ao-khoac-trench-coat' THEN 3 ELSE 2 END
WHERE p.image_url LIKE CONCAT('/images/products/', p.slug, '-%')
  AND NOT EXISTS (SELECT 1 FROM product_images i WHERE i.product_id = p.id)
  AND NOT EXISTS (SELECT 1 FROM product_variants v WHERE v.product_id = p.id);

-- 6. Biến thể: mỗi màu đủ size theo loại đồ
INSERT INTO product_variants (product_id, sku, color, size, product_color_id)
SELECT p.id, CONCAT('P', p.id, '-', UPPER(pc.color_code), '-', CASE s.size WHEN 'Một cỡ' THEN 'F' ELSE s.size END), pc.display_name, s.size, pc.id
FROM products p
JOIN product_colors pc ON pc.product_id = p.id
JOIN (
    SELECT 1 AS stt, 'TOP' AS guide, 'S' AS size
    UNION ALL SELECT 2, 'TOP', 'M' UNION ALL SELECT 3, 'TOP', 'L' UNION ALL SELECT 4, 'TOP', 'XL'
    UNION ALL SELECT 1, 'OUTERWEAR', 'S' UNION ALL SELECT 2, 'OUTERWEAR', 'M' UNION ALL SELECT 3, 'OUTERWEAR', 'L' UNION ALL SELECT 4, 'OUTERWEAR', 'XL'
    UNION ALL SELECT 1, 'DRESS', 'S' UNION ALL SELECT 2, 'DRESS', 'M' UNION ALL SELECT 3, 'DRESS', 'L'
    UNION ALL SELECT 1, 'BOTTOM', '29' UNION ALL SELECT 2, 'BOTTOM', '30' UNION ALL SELECT 3, 'BOTTOM', '31' UNION ALL SELECT 4, 'BOTTOM', '32'
    UNION ALL SELECT 1, 'ACCESSORY', 'Một cỡ'
) s ON s.guide = p.size_guide_type
WHERE EXISTS (SELECT 1 FROM product_images i WHERE i.product_id = p.id AND i.public_id LIKE 'demo-v101:%')
  AND NOT EXISTS (SELECT 1 FROM product_variants v WHERE v.product_id = p.id)
ORDER BY p.id, pc.sort_order, s.stt;

-- 7. Tồn kho mẫu 0 đến 12 cái mỗi size ở từng chi nhánh, có vài ô hết hàng để thử bộ lọc
INSERT INTO branch_inventory (branch_id, variant_id, quantity)
SELECT b.id, v.id, MOD(v.id * 7 + b.id * 5, 13)
FROM product_variants v
JOIN products p ON p.id = v.product_id
CROSS JOIN store_branches b
WHERE EXISTS (SELECT 1 FROM product_images pi WHERE pi.product_id = p.id AND pi.public_id LIKE 'demo-v101:%')
  AND NOT EXISTS (SELECT 1 FROM branch_inventory i WHERE i.branch_id = b.id AND i.variant_id = v.id);
