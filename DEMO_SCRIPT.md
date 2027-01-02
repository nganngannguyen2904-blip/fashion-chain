# Kịch Bản Demo Bảo Vệ Đồ Án (5 Phút) — NẾP Fashion Chain

Chuẩn bị sẵn **2 cửa sổ trình duyệt** (và mở sẵn **SSMS** + tab **Cloudinary Media Library**):
- **Cửa sổ 1 (Trình duyệt thường):** Đăng nhập Khách hàng (`customer1@fashion.vn` / `123456`).
- **Cửa sổ 2 (Ẩn danh `Ctrl + Shift + N`):** Đăng nhập Admin (`admin@fashion.vn` / `123456`) hoặc Nhân viên (`staff.hn@fashion.vn` / `123456`).

## Luồng trình bày mượt (5 phút)

1. **Phút 1 — Trang chủ, Danh mục & Ảnh lật mặt (Cửa sổ 1)**
   - Giới thiệu **Carousel Chiến dịch 2027** (tự lướt 5s + nút `<`/`>` + video nền).
   - Bấm vào thẻ mã **`WELCOME10` / `FREESHIP`** ở thanh khuyến mãi → tự sao chép & lưu vào DB (`user_saved_vouchers`).
   - Mở **Hàng mới về** → rê chuột vào **Áo Hoodie nỉ Boxy xám tiêu 2027 / Áo sơ mi Oxford / Quần jeans wash** để show lật mặt trước/sau.
   - Mở chi tiết sản phẩm → chọn màu, size, xem **tồn kho thực tế theo 3 chi nhánh (Hà Nội, Đà Nẵng, TP.HCM)**.

2. **Phút 2 — Giỏ hàng, Áp mã đã lưu & Thanh toán VietQR**
   - Thêm vào giỏ → mở **Thanh toán** → chọn nhanh mã ở mục **Mã bạn đã lưu**.
   - Chọn **Thanh toán trước bằng mã QR** → đặt hàng → show mã **VietQR MB Bank (`0936019062`)** tự sinh **đúng số tiền đơn hàng** và nội dung CK → bấm xác nhận thanh toán.

3. **Phút 3 — Thông báo Realtime, Tự cấp mã vận đơn & In hóa đơn (Cửa sổ 2)**
   - Chuyển sang **Admin**: chỉ rõ mục **Đơn hàng** tự nhảy badge **`1`**, dòng đơn mới **in đậm + nhãn `MỚI`**.
   - Bấm **Xử lý** vào đơn → quay ra thấy badge giảm và dòng hết in đậm.
   - Chuyển trạng thái: *Đã xác nhận* → *Đang chuẩn bị* → *Đang giao* (chỉ rõ **Mã vận đơn `GHN-...` tự động sinh**) → *Hoàn tất*.
   - Bấm **In hóa đơn** (`@media print` sạch đẹp không dính sidebar).
   - Sang **Cửa sổ 1** (**Đơn hàng của tôi**): show **thanh tiến trình 5 bước xanh lá**.

4. **Phút 4 — Đổi trả 5 bước & Chat WebSocket 2 chiều**
   - Tại đơn vừa hoàn tất (Cửa sổ 1), gửi yêu cầu đổi trả → chỉ rõ **form tự ẩn, chặn gửi trùng** và hiện **thanh tiến trình đổi trả 5 bước**.
   - Bấm nút nổi **Chat với cửa hàng** góc dưới phải → nhắn 1 câu → qua **Cửa sổ 2** (`/admin/chat`) thấy tin nhắn hiện **realtime** (cả Admin lẫn Nhân viên đều nhận được chuông & hộp thư `/topic/chat.staff`), trả lời lại → bên khách hàng nhảy ngay lập tức.

5. **Phút 5 — Cloudinary, SQL Server, Xuất CSV & Bảo mật JWT**
   - Tại **Admin → Sản phẩm**, upload 1 ảnh sản phẩm mới → mở ảnh kiểm tra URL **`https://res.cloudinary.com/...`** và mở **Cloudinary Media Library (`fashion-chain/products`)**.
   - Mở **Bảng điều khiển** (`/admin`) → lọc doanh thu theo chi nhánh → bấm **Xuất CSV** (UTF-8 BOM mở chuẩn tiếng Việt trên Excel).
   - Mở **SSMS (`localhost\SQLEXPRESS` → `fashion_chain`)** → `SELECT TOP 5 * FROM products` chứng minh lưu dữ liệu thật chuẩn tiếng Việt `NVARCHAR` + có file script [sqlserver_schema.sql](sqlserver_schema.sql) (47 bảng, 85 khóa ngoại).
   - Mở DevTools (`F12 → Application → Cookies`) chỉ cookie **`ACCESS_TOKEN` (`HttpOnly`, `SameSite=Lax`)** và chứng minh phân quyền RBAC (Khách hàng vào `/admin` bị chặn `403`).
