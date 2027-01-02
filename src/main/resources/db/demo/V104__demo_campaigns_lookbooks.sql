-- V104: Dữ liệu mẫu Campaign (Hero Video + Seasonal Campaign) và Lookbook / Shop The Look liên kết sản phẩm thật.

INSERT INTO campaigns (
    title, subtitle, description, campaign_type,
    video_url, poster_url, banner_url,
    cta_label, cta_url, secondary_cta_label, secondary_cta_url,
    active, display_order
) VALUES
(
    'CHIẾN DỊCH NẾP 2027',
    'Thiết kế tối giản. Phong cách bền lâu.',
    'Những thiết kế tối giản dành cho cuộc sống thường ngày. Chọn màu, chọn size và kiểm tra tồn kho trực tiếp tại 3 chi nhánh NẾP.',
    'HERO_VIDEO',
    '/videos/nep-campaign-2026.mp4',
    '/images/banners/trang-chu-hero.jpg',
    '/images/banners/trang-chu-hero.jpg',
    'KHÁM PHÁ BỘ SƯU TẬP',
    '/products',
    'XEM VIDEO GIỚI THIỆU',
    '/lookbook',
    TRUE,
    1
),
(
    'XUÂN / HÈ 2027',
    'Nhẹ nhàng. Thoải mái mỗi ngày.',
    'Chất liệu linen thoáng nhẹ, cotton 240gsm và những đường cắt gọn gàng cho nhịp sống đô thị từ sáng đến tối.',
    'SEASONAL',
    NULL,
    '/images/banners/banner-xuan-he-2027.jpg',
    '/images/banners/banner-xuan-he-2027.jpg',
    'XEM BỘ PHỐI ĐỒ',
    '/lookbook/everyday-essentials',
    'XEM HÀNG MỚI',
    '/products?sort=new',
    TRUE,
    2
),
(
    'NỔI BẬT 2027 · ƯU ĐÃI ĐẶC BIỆT',
    'Cắt may chuẩn phom. Ưu đãi thành viên.',
    'Khám phá các thiết kế bán chạy nhất trên 3 chi nhánh toàn quốc cùng ưu đãi giảm đến 25% và miễn phí vận chuyển từ 500.000 ₫.',
    'SEASONAL',
    NULL,
    '/images/banners/banner-noi-bat-2027.jpg',
    '/images/banners/banner-noi-bat-2027.jpg',
    'SĂN ƯU ĐÃI NGAY',
    '/products?onSale=true',
    'GỢI Ý THÔNG MINH',
    '/discover',
    TRUE,
    3
);

INSERT INTO lookbooks (
    title, slug, season, subtitle, description, cover_image_url, gallery_images, active, display_order
) VALUES
(
    'PHONG CÁCH CÔNG SỞ',
    'the-office-edit',
    'BỘ SƯU TẬP CÔNG SỞ 2027',
    'Thanh lịch từ phòng họp đến những buổi hẹn cuối ngày.',
    'Bản phối công sở tối giản với sơ mi Oxford, áo blazer dáng chuẩn và quần kaki ống suông — dễ mặc, đứng phom và luôn chỉn chu.',
    '/images/products/ao-khoac-ao-blazer-basic-be-1.jpg',
    '/images/products/ao-khoac-ao-blazer-basic-be-2.jpg
/images/products/ao-so-mi-oxford-dai-tay-trang-1.jpg
/images/products/quan-kaki-ong-suong-nau-1.jpg',
    TRUE,
    1
),
(
    'ĐỒ MẶC HẰNG NGÀY',
    'everyday-essentials',
    'XUÂN / HÈ 2027',
    'Những món đồ cốt lõi bạn có thể mặc lặp lại mỗi tuần.',
    'Cotton thoáng mát, phom dáng thoải mái và bảng màu trung tính dễ kết hợp cho mọi lịch trình thường ngày.',
    '/images/products/ao-thun-basic-cotton-trang-1.jpg',
    '/images/products/ao-so-mi-linen-co-tau-be-1.jpg
/images/products/quan-jeans-straight-xanh-nhat-1.jpg
/images/products/ao-khoac-bomber-reu-1.jpg',
    TRUE,
    2
),
(
    'PHONG CÁCH CUỐI TUẦN',
    'weekend-style',
    'PHONG CÁCH ĐÔ THỊ 2027',
    'Nhẹ nhàng, tự do và đủ nổi bật cho cuối tuần.',
    'Kết hợp áo khoác denim, áo thun oversize và quần jeans phom suông tạo nên tổng thể phóng khoáng, dễ di chuyển.',
    '/images/products/ao-khoac-jeans-xanh-nhat-1.jpg',
    '/images/products/ao-thun-oversize-graphic-den-1.jpg
/images/products/quan-jeans-baggy-xanh-nhat-1.jpg
/images/products/quan-kaki-quan-short-kaki-be-1.jpg',
    TRUE,
    3
),
(
    'BỘ SƯU TẬP TỐI GIẢN',
    'minimal-collection',
    'THIẾT KẾ VƯỢT THỜI GIAN',
    'Ít chi tiết hơn, nhiều sự tinh tế hơn.',
    'Tập trung vào tỷ lệ trang phục, độ rủ của vải và các gam màu trung tính Ivory, Olive, Charcoal đặc trưng của NẾP.',
    '/images/products/vay-dam-dam-suong-cong-so-den-1.jpg',
    '/images/products/ao-so-mi-lua-nu-hong-1.jpg
/images/products/vay-dam-chan-vay-chu-a-den-1.jpg
/images/products/ao-khoac-trench-coat-be-1.jpg',
    TRUE,
    4
);

-- Liên kết sản phẩm thật trong bảng products với từng Lookbook
INSERT INTO lookbook_items (lookbook_id, product_id, styling_note, hotspot_x, hotspot_y, sort_order)
SELECT l.id, p.id, 'Lớp khoác ngoài chuẩn phom công sở', 48, 36, 1
FROM lookbooks l JOIN products p ON p.slug = 'ao-blazer-basic'
WHERE l.slug = 'the-office-edit';

INSERT INTO lookbook_items (lookbook_id, product_id, styling_note, hotspot_x, hotspot_y, sort_order)
SELECT l.id, p.id, 'Sơ mi Oxford nền trắng sáng mặt', 52, 46, 2
FROM lookbooks l JOIN products p ON p.slug = 'so-mi-oxford-dai-tay'
WHERE l.slug = 'the-office-edit';

INSERT INTO lookbook_items (lookbook_id, product_id, styling_note, hotspot_x, hotspot_y, sort_order)
SELECT l.id, p.id, 'Quần ống suông tôn dáng', 46, 72, 3
FROM lookbooks l JOIN products p ON p.slug = 'quan-kaki-ong-suong'
WHERE l.slug = 'the-office-edit';

INSERT INTO lookbook_items (lookbook_id, product_id, styling_note, hotspot_x, hotspot_y, sort_order)
SELECT l.id, p.id, 'Đầm công sở tối giản thay đổi linh hoạt', 68, 60, 4
FROM lookbooks l JOIN products p ON p.slug = 'dam-suong-cong-so'
WHERE l.slug = 'the-office-edit';

-- EVERYDAY ESSENTIALS
INSERT INTO lookbook_items (lookbook_id, product_id, styling_note, hotspot_x, hotspot_y, sort_order)
SELECT l.id, p.id, 'Áo thun cotton 100% mặc hàng ngày', 50, 38, 1
FROM lookbooks l JOIN products p ON p.slug = 'ao-thun-basic-cotton'
WHERE l.slug = 'everyday-essentials';

INSERT INTO lookbook_items (lookbook_id, product_id, styling_note, hotspot_x, hotspot_y, sort_order)
SELECT l.id, p.id, 'Sơ mi linen cổ tàu khoác nhẹ', 38, 48, 2
FROM lookbooks l JOIN products p ON p.slug = 'so-mi-linen-co-tau'
WHERE l.slug = 'everyday-essentials';

INSERT INTO lookbook_items (lookbook_id, product_id, styling_note, hotspot_x, hotspot_y, sort_order)
SELECT l.id, p.id, 'Quần jeans straight cân bằng tỷ lệ', 52, 74, 3
FROM lookbooks l JOIN products p ON p.slug = 'quan-jeans-straight'
WHERE l.slug = 'everyday-essentials';

INSERT INTO lookbook_items (lookbook_id, product_id, styling_note, hotspot_x, hotspot_y, sort_order)
SELECT l.id, p.id, 'Quần kaki chinos gam màu be ấm', 64, 68, 4
FROM lookbooks l JOIN products p ON p.slug = 'quan-kaki-chinos'
WHERE l.slug = 'everyday-essentials';

-- WEEKEND STYLE
INSERT INTO lookbook_items (lookbook_id, product_id, styling_note, hotspot_x, hotspot_y, sort_order)
SELECT l.id, p.id, 'Áo khoác denim tạo điểm nhấn', 48, 35, 1
FROM lookbooks l JOIN products p ON p.slug = 'ao-khoac-jeans'
WHERE l.slug = 'weekend-style';

INSERT INTO lookbook_items (lookbook_id, product_id, styling_note, hotspot_x, hotspot_y, sort_order)
SELECT l.id, p.id, 'Áo thun oversize mặc trong thoải mái', 54, 48, 2
FROM lookbooks l JOIN products p ON p.slug = 'ao-thun-oversize-graphic'
WHERE l.slug = 'weekend-style';

INSERT INTO lookbook_items (lookbook_id, product_id, styling_note, hotspot_x, hotspot_y, sort_order)
SELECT l.id, p.id, 'Quần jeans baggy phóng khoáng', 46, 75, 3
FROM lookbooks l JOIN products p ON p.slug = 'quan-jeans-baggy'
WHERE l.slug = 'weekend-style';

INSERT INTO lookbook_items (lookbook_id, product_id, styling_note, hotspot_x, hotspot_y, sort_order)
SELECT l.id, p.id, 'Áo khoác bomber cho buổi tối mát', 66, 42, 4
FROM lookbooks l JOIN products p ON p.slug = 'ao-khoac-bomber'
WHERE l.slug = 'weekend-style';

-- MINIMAL COLLECTION
INSERT INTO lookbook_items (lookbook_id, product_id, styling_note, hotspot_x, hotspot_y, sort_order)
SELECT l.id, p.id, 'Đầm suông đen tối giản dễ phối', 50, 48, 1
FROM lookbooks l JOIN products p ON p.slug = 'dam-suong-cong-so'
WHERE l.slug = 'minimal-collection';

INSERT INTO lookbook_items (lookbook_id, product_id, styling_note, hotspot_x, hotspot_y, sort_order)
SELECT l.id, p.id, 'Sơ mi lụa mềm rủ nhẹ nhàng', 42, 36, 2
FROM lookbooks l JOIN products p ON p.slug = 'so-mi-lua-nu'
WHERE l.slug = 'minimal-collection';

INSERT INTO lookbook_items (lookbook_id, product_id, styling_note, hotspot_x, hotspot_y, sort_order)
SELECT l.id, p.id, 'Chân váy chữ A tôn eo', 55, 70, 3
FROM lookbooks l JOIN products p ON p.slug = 'chan-vay-chu-a'
WHERE l.slug = 'minimal-collection';

INSERT INTO lookbook_items (lookbook_id, product_id, styling_note, hotspot_x, hotspot_y, sort_order)
SELECT l.id, p.id, 'Áo polo pique cổ điển', 66, 40, 4
FROM lookbooks l JOIN products p ON p.slug = 'ao-thun-polo-pique'
WHERE l.slug = 'minimal-collection';
