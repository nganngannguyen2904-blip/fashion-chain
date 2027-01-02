# Danh sách màn hình cần chụp cho tài liệu

Chạy ứng dụng (`mvn spring-boot:run`), mở `http://localhost:8080`. Mọi tài khoản mẫu có mật khẩu `123456`.
Chụp cửa sổ trình duyệt rộng khoảng 1280 px (trừ mục "Giao diện điện thoại"). Đặt tên file theo cột **File** và lưu vào `docs/screenshots/`.

Mẹo: dùng hai trình duyệt khác nhau (hoặc một cửa sổ ẩn danh) khi cần đăng nhập hai tài khoản cùng lúc (chat, thông báo).

## 1. Khách vãng lai và xác thực

| # | File | Màn hình | URL | Tài khoản | Cần thấy trong ảnh |
|---|------|----------|-----|-----------|--------------------|
| 1 | `01-home.png` | Trang chủ | `/` | (chưa đăng nhập) | Header cam (chọn chi nhánh, ô tìm kiếm), carousel, 6 danh mục ảnh tròn, "Gợi ý hôm nay" 12 thẻ có "Đã bán" và "Còn ở n/3 chi nhánh" |
| 2 | `02-register.png` | Đăng ký | `/auth/register` | (chưa đăng nhập) | Form; bấm Đăng ký khi để trống để hiện lỗi kiểm tra |
| 3 | `03-login.png` | Đăng nhập | `/auth/login` | (chưa đăng nhập) | Form đăng nhập |
| 4 | `04-cookies.png` | Cookie JWT | DevTools → Application → Cookies | customer1@fashion.vn | `ACCESS_TOKEN`, `REFRESH_TOKEN` có cờ HttpOnly; `XSRF-TOKEN` |

## 2. Khách hàng (customer1@fashion.vn)

| # | File | Màn hình | URL | Cần thấy trong ảnh |
|---|------|----------|-----|--------------------|
| 5 | `05-products.png` | Danh sách sản phẩm + bộ lọc | `/products?branch=3&size=M&sort=sold` | Bộ lọc chi nhánh / giá / size / màu, tab sắp xếp "Bán chạy" đang chọn |
| 6 | `06-product-stock.png` | Chi tiết + tồn kho từng chi nhánh | `/products/ao-thun-basic-cotton` | Chọn **Trắng / M**: Hà Nội Hết, Đà Nẵng Hết, TP.HCM 12 |
| 7 | `07-cart.png` | Giỏ hàng nhóm theo chi nhánh | `/cart` | Thêm Áo thun Oversize Graphic (Hà Nội) và Basic Cotton Trắng/M (TP.HCM) → 2 nhóm, mỗi nhóm có phí vận chuyển riêng, tổng "2 đơn" |
| 8 | `08-cart-error.png` | Vượt tồn kho | `/products/ao-thun-basic-cotton` | Chọn Trắng / M, nhập 50, Thêm vào giỏ → "Chỉ còn 12…" |
| 9 | `09-checkout.png` | Thanh toán | `/orders/checkout` | Với giỏ ở ảnh 7: header rút gọn, tóm tắt Tạm tính / Phí vận chuyển / Giảm giá / Tổng bên phải, nút "Đặt 2 đơn hàng" |
| 10 | `10-orders-split.png` | Đặt hàng thành công, tách đơn | `/orders?placed` | Bấm "Đặt 2 đơn hàng" ở ảnh 9 → 2 đơn Chờ xác nhận, mỗi chi nhánh một đơn |
| 11 | `11-order-placed.png` | Đặt hàng thành công | `/orders/{id}?placed` | Thông báo thành công, mã FC…, chi nhánh xuất hàng |
| 12 | `12-orders.png` | Đơn hàng của tôi | `/orders` | Danh sách với nhãn trạng thái màu |
| 13 | `13-bell.png` | Chuông thông báo | bất kỳ trang | Mở chuông ngay sau khi nhân viên xác nhận đơn (xem #20) |
| 14 | `14-chat-customer.png` | Chat với cửa hàng | `/chat` | Lịch sử hội thoại 2 chiều |
| 15 | `15-profile.png` | Tài khoản / ảnh đại diện | `/profile` | Form tải ảnh (cần cấu hình Cloudinary để có ảnh thật) |

## 3. Nhân viên (staff.hcm@fashion.vn, chi nhánh TP.HCM)

| # | File | Màn hình | URL | Cần thấy trong ảnh |
|---|------|----------|-----|--------------------|
| 16 | `16-staff-dashboard.png` | Tổng quan chi nhánh | `/admin` | Chỉ số liệu TP.HCM, thẻ trạng thái, biểu đồ |
| 17 | `17-staff-orders.png` | Đơn của chi nhánh | `/admin/orders` | Chỉ có đơn TP.HCM, lọc trạng thái |
| 18 | `18-order-detail.png` | Xử lý đơn | `/admin/orders/9` | Nút "Chuyển sang: Đã xác nhận" và "Hủy đơn" |
| 19 | `19-skip-step.png` | (tuỳ chọn) Chặn nhảy bước | — | Có test tự động; giao diện chỉ hiện bước kế tiếp nên không chụp được trực tiếp |
| 20 | `20-realtime.png` | Thông báo real-time | `/admin/orders/9` + trang của customer1 | Hai cửa sổ cạnh nhau: bấm xác nhận → chuông khách +1 |
| 21 | `21-staff-inventory.png` | Tồn kho (chỉ xem) | `/admin/inventory` | Không có nút Lưu với nhân viên |
| 22 | `22-chat-staff.png` | Chat phía cửa hàng | `/admin/chat` | Danh sách hội thoại bên trái, khung chat bên phải |
| 23 | `23-forbidden.png` | Không có quyền | `/admin/branches` | Trang lỗi 403 |

## 4. Quản lý chi nhánh (manager.dn@fashion.vn, Đà Nẵng)

| # | File | Màn hình | URL | Cần thấy trong ảnh |
|---|------|----------|-----|--------------------|
| 24 | `24-manager-inventory.png` | Sửa tồn kho chi nhánh | `/admin/inventory` | Ô số lượng + nút Lưu; dòng hết hàng được tô màu; sau khi lưu có thông báo |
| 25 | `25-manager-other-branch.png` | Đơn chi nhánh khác | `/admin/orders/9` | Trang lỗi 403 (đơn thuộc TP.HCM) |

## 5. Quản trị viên (admin@fashion.vn)

| # | File | Màn hình | URL | Cần thấy trong ảnh |
|---|------|----------|-----|--------------------|
| 26 | `26-admin-dashboard.png` | Thống kê toàn chuỗi | `/admin?year=2026` | Doanh thu năm, biểu đồ đường theo tháng, cột theo chi nhánh |
| 27 | `27-branches.png` | Quản lý chi nhánh | `/admin/branches` | Danh sách, nhãn trạng thái, nút "Tạm ngưng" / "Mở lại" |
| 28 | `28-categories.png` | Quản lý danh mục | `/admin/categories` | Danh sách, form thêm |
| 29 | `29-products.png` | Quản lý sản phẩm | `/admin/products` | Ảnh, giá, trạng thái |
| 30 | `30-product-form.png` | Thêm/sửa sản phẩm | `/admin/products/new` | Màu, size, chọn ảnh (upload Cloudinary) |
| 31 | `31-upload-error.png` | Upload sai định dạng | `/admin/products/new` | Chọn file .txt → "Chỉ chấp nhận file ảnh" |
| 32 | `32-all-orders.png` | Đơn toàn chuỗi | `/admin/orders` | Lọc theo chi nhánh |

## 6. Khác

| # | File | Màn hình | Cách làm |
|---|------|----------|----------|
| 33 | `33-404.png` | Trang không tồn tại | Đăng nhập rồi mở `/khong-co-trang-nay` |
| 34 | `34-mobile-home.png` | Giao diện điện thoại | DevTools → Toggle device (iPhone 12), trang chủ lưới 2 cột, ô tìm kiếm xuống dòng, nút Chat nổi |
| 35 | `35-api-login.png` | Đăng nhập qua REST API | Postman: `POST /api/auth/login` body `{"email":"customer1@fashion.vn","password":"123456"}` → trả accessToken, refreshToken |
| 36 | `36-tests.png` | Kết quả kiểm thử | Terminal: `mvn test` → `BUILD SUCCESS` |

Sau khi chụp các bước làm thay đổi dữ liệu (đặt hàng, xác nhận đơn, chat), có thể nạp lại dữ liệu mẫu bằng `database/schema.sql` rồi `database/data.sql`.
