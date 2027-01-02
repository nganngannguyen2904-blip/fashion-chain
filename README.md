# NẾP (Fashion Chain) — Hệ thống bán quần áo chuỗi 3 chi nhánh

Website thương mại điện tử mô hình chuỗi cửa hàng thời trang (**3 chi nhánh: Hà Nội · Đà Nẵng · TP.HCM**), **100% tiếng Việt**, tích hợp đầy đủ **JWT + RBAC (4 vai trò)**, **WebSocket Realtime**, **Thanh toán VietQR MB Bank**, **Quên mật khẩu OTP Gmail**, **In hóa đơn** & **Xuất báo cáo doanh thu CSV**.

## Công nghệ sử dụng

| Phần | Công nghệ |
|---|---|
| **Backend** | Java 17/21, Spring Boot 3.3.5, Spring Data JPA (Hibernate 6), Spring Security (JWT HttpOnly Cookie), Spring Mail (Gmail SMTP OTP) |
| **Frontend** | Thymeleaf, Bootstrap 5.3.3, Bootstrap Icons, JavaScript thuần, Chart.js |
| **Database** | **Microsoft SQL Server** (`localhost\SQLEXPRESS`, file DDL [`sqlserver_schema.sql`](sqlserver_schema.sql) — 47 bảng `NVARCHAR`, 85 khóa ngoại), hỗ trợ thêm MySQL 8 (Flyway `V1`–`V15`) và H2 demo (`./data/fashion_chain_demo`) |
| **Realtime & Media** | WebSocket STOMP (chat popup 2 chiều + badge thông báo `1, 2...` + in đậm dòng mới), Cloudinary CDN (tự fallback `/uploads`) |

## Phân quyền 4 vai trò (tài khoản mẫu — mật khẩu chung: `123456`)

| Vai trò | Email đăng nhập | Phạm vi |
|---|---|---|
| **ADMIN** | `admin@fashion.vn` | Toàn quyền hệ thống, 3 chi nhánh, sản phẩm, chiến dịch, mã giảm giá, nhân sự, xuất CSV doanh thu |
| **BRANCH_MANAGER** | `manager.hn@fashion.vn` · `manager.dn@fashion.vn` · `manager.hcm@fashion.vn` | Quản lý tồn kho, điều chuyển, đơn hàng, đổi trả và nhân viên của chi nhánh phụ trách |
| **STAFF** | `staff.hn@fashion.vn` · `staff.hcm@fashion.vn` | Xử lý đơn hàng, trả lời hỏi đáp, xác nhận lịch hẹn, nhắn tin hỗ trợ khách hàng |
| **CUSTOMER** | `customer1@fashion.vn` · `customer2@fashion.vn` | Mua sắm, lưu mã giảm giá vào DB, đặt hàng, thanh toán VietQR, theo dõi đơn & đổi trả 5 bước, in hóa đơn, chat realtime |

## Tính năng nổi bật
- **Trang chủ Chiến dịch 2027**: Carousel tự chuyển slide mỗi 5 giây (giữ nguyên nút lướt `<` / `>`), video chiến dịch, ảnh sản phẩm thuần túy không người mẫu.
- **Sản phẩm & Ảnh lật mặt trước/sau**: Ảnh flatlay studio đồng bộ, rê chuột lật xem mặt sau, chọn màu đổi ảnh tức thì, quản lý kho độc lập theo 3 chi nhánh × màu × size.
- **Lưu mã giảm giá vào Database (`V15`)**: Khách bấm sao chép trên thanh khuyến mãi → tự lưu vào bảng `user_saved_vouchers` để chọn dùng ngay tại trang thanh toán trên mọi thiết bị.
- **Đặt hàng & Thanh toán trước bằng mã QR (VietQR MB Bank)**: Tự sinh đúng số tiền & nội dung chuyển khoản theo từng đơn hàng (`NGUYỄN BẢO NGÂN · 0936019062`).
- **Tự cấp mã vận đơn & Thanh tiến trình xanh lá**: Khi chuyển sang *Đang giao*, hệ thống tự cấp mã `GHN-<mã đơn>`; cả đơn hàng và yêu cầu đổi trả 5 bước đều sáng xanh theo từng mốc, **chặn gửi trùng đổi trả** cho sản phẩm đã gửi.
- **Thông báo Realtime & Chat popup góc phải**: Có đơn mới, hủy đơn, đổi trả, tin nhắn mới → tự nhảy số `1, 2...` trên menu Admin/Nhân viên và in đậm dòng mới đến khi bấm vào xem.
- **In hóa đơn & Xuất báo cáo CSV (UTF-8 BOM)**: In hóa đơn sạch đẹp trên cả trang khách và trang Admin; xuất file CSV doanh thu mở trực tiếp bằng Microsoft Excel không lỗi dấu tiếng Việt.

## Cấu hình `.env` (không commit file này lên GitHub)

```properties
# Gmail SMTP gửi OTP quên mật khẩu (App Password 16 ký tự viết liền)
MAIL_HOST=smtp.gmail.com
MAIL_PORT=587
MAIL_USERNAME=your_gmail@gmail.com
MAIL_PASSWORD=your16charapppass

# Microsoft SQL Server (profile sqlserver — khuyến nghị khi bảo vệ)
SQLSERVER_URL=jdbc:sqlserver://localhost:1433;databaseName=fashion_chain;encrypt=true;trustServerCertificate=true
SQLSERVER_USERNAME=sa
SQLSERVER_PASSWORD=your_sqlserver_password

# Cloudinary (lấy Cloud Name, API Key, API Secret tại Cloudinary Console > Dashboard)
CLOUDINARY_CLOUD_NAME=your_cloud_name
CLOUDINARY_API_KEY=your_api_key
CLOUDINARY_API_SECRET=your_api_secret
```

## Chạy nhanh dự án

```powershell
# Chế độ Microsoft SQL Server (tạo DB fashion_chain từ sqlserver_schema.sql trước)
mvn spring-boot:run "-Dspring-boot.run.profiles=sqlserver"

# Chế độ demo (H2 tương thích MySQL, lưu file bền vững tại ./data/)
mvn spring-boot:run "-Dspring-boot.run.profiles=demo"
```

Chạy kiểm thử tự động (**213/213 test pass** trên 40 file kiểm thử):
```powershell
mvn test
```

- Tài liệu kiến trúc (ERD, JWT, WebSocket, Cloudinary, RBAC 4 vai trò): [BAO_CAO_KIEN_TRUC.md](BAO_CAO_KIEN_TRUC.md).
- Kịch bản trình bày bảo vệ 5 phút: [DEMO_SCRIPT.md](DEMO_SCRIPT.md).
