# UI_TEST_REPORT — KIỂM THỬ GIAO DIỆN & RESPONSIVE NẾP

## 1. Phạm vi kiểm thử giao diện
Kiểm thử trực tiếp trên trình duyệt thực tế tại `http://localhost:8080` với phong cách mới **Modern Editorial Fashion – Premium Contemporary** (Warm Ivory `#F3EFE8`, Espresso `#29231F`, Wine Burgundy `#713C45`, Terracotta `#B47B59`, Sand `#D8CFC3`, Muted Sage `#7B806A`, White `#FFFFFF`).

## 2. Kết quả theo trang & kích thước màn hình

| Trang | Desktop (`1280×800`) | Tablet (`768×1024`) | Mobile (`390×844`) | Lỗi JS Console | Tràn ngang (`scrollWidth > innerWidth`) | Trạng thái |
|---|---|---|---|---|---|---|
| Trang chủ (`/`) | Đủ 12 section, Hero Video chạy thật, phân tầng nền Ivory/White/Sand/Wine/Espresso rõ ràng | Bố cục chuyển cột gọn, không cắt chữ | Mobile menu drawer mở/đóng mượt, product card 2 cột đều | 0 | 0 (`375.2px`) | **PASS** |
| Danh sách sản phẩm (`/products`) | Header Espresso + viền Wine, sidebar thu gọn, thẻ `4:5` hover đổi ảnh `-2.jpg` mượt | Lưới 2 cột thoáng (`344px`/thẻ), nút mở filter drawer rõ | Lưới 2 cột (`162px`/thẻ), ảnh rõ nét, badge không che sản phẩm | 0 | 0 (`375.2px` / `752.8px`) | **PASS** |
| Chi tiết sản phẩm (`/products/ao-thun-nu-co-tron`) | Gallery lớn, đồng bộ màu–ảnh–thumbnail 100%, nút `Thêm vào giỏ hàng` Wine Burgundy nổi bật | Bố cục thoáng, bảng tồn kho 7 chi nhánh rõ ràng | Thanh nút mua bám đáy màn hình dễ thao tác | 0 | 0 | **PASS** |
| Giỏ hàng (`/cart`) & Checkout (`/orders/checkout`) | Nhóm sản phẩm theo chi nhánh, ảnh đúng màu đã chọn, áp voucher cập nhật tức thì | Chuyển 1 cột rõ ràng, tóm tắt đơn dễ đọc | Thao tác +/- số lượng & đặt hàng mượt | 0 | 0 | **PASS** |
| Hệ thống cửa hàng (`/stores`) | Header Espresso + pill Wine Burgundy lọc 3 miền, hiển thị đủ 7 chi nhánh | Lưới 2 cột gọn gàng | 1 cột dễ đọc, nút gọi điện & xem hàng rõ | 0 | 0 | **PASS** |
| Đăng nhập (`/auth/login`) | Form căn giữa, thông báo lỗi rõ, CTA Wine Burgundy | Gọn gàng | Dễ nhập liệu (font 16px chống zoom iOS) | 0 | 0 | **PASS** |
| Admin Shell (`/admin`, `/admin/branches`, `/admin/transfers`, `/admin/campaigns`) | Sidebar Espresso + active Wine Burgundy, KPI & bảng sạch sẽ | Sidebar ẩn thành drawer mobile | Thao tác được trên bảng cuộn ngang `.table-responsive` | 0 | 0 | **PASS** |

## 3. Các vấn đề giao diện đã phát hiện và xử lý trong đợt QA
1. **Đã sửa — Contrast icon kính lúp trên `/stores`**: Chuyển icon tìm kiếm bên trong ô input trắng sang màu `var(--fc-ink)` để hiển thị rõ nét trên nền banner Espresso.
2. **Đã sửa — Khoảng đệm đáy Hero Video với Promo Dock**: Tăng `padding-bottom` của `.nep-hero-inner` và bỏ `loading="lazy"` ở ảnh thẻ promo trong thanh `"Khuyến mãi của bạn"` để ảnh hiển thị tức thì và không che nút CTA chính.
3. **Đã sửa — Đồng bộ số chi nhánh**: Cập nhật nhãn `"3 chi nhánh"` còn sót trong thẻ promo `FASHION50K` sang `"7 chi nhánh"`.
4. **Đề xuất tinh chỉnh nhẹ (LOW)**:
   - Bổ sung ảnh cửa hàng riêng biệt cho từng trong 7 chi nhánh (hiện tại 7 chi nhánh đang dùng luân phiên 2 ảnh mẫu trong thư mục `static/images/banners/`).
   - Chuẩn hóa nhãn 2 trạng thái đơn trên legend biểu đồ `Tỷ lệ đơn theo trạng thái` tại `/admin` để không lặp tên `"Đang giao"`.
