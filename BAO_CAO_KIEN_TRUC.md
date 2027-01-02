# Báo Cáo Kiến Trúc Hệ Thống — NẾP Fashion Chain

Tài liệu tóm tắt kỹ thuật phục vụ bảo vệ đồ án môn **Lập trình Web** (Spring Boot + Thymeleaf + Bootstrap + JPA + SQL Server + WebSocket + JWT + Cloudinary).

---

## 1. Kiến trúc tổng thể (100% Backend Java)

- **Ngôn ngữ & Framework:** Java 17/21, Spring Boot 3.3.5, Spring MVC + Thymeleaf, Bootstrap 5.3.3.
- **Phân tầng rõ ràng:**
  - `controller/web` & `controller/api` (42 controller): nhận request SSR Thymeleaf và REST JSON.
  - `service`: xử lý nghiệp vụ, kiểm soát `@Transactional` chống âm tồn kho, gửi thông báo sau commit (`afterCommit`).
  - `repository` (43 Spring Data JPA repository): 100% JPQL / derived query an toàn, chống SQL Injection.
  - `entity`: ánh xạ ORM 47 bảng chuẩn `NVARCHAR` trên Microsoft SQL Server.
  - `security`: `JwtAuthFilter`, `JwtService`, `AuthCookies`, `SecurityConfig`.
  - `websocket`: `WebSocketConfig`, `StompAccessGuard`, `ChatWsController`.

```mermaid
flowchart LR
    U[Trình duyệt / Khách hàng & Quản trị] -->|HTTP + Cookie JWT HttpOnly| SC[SecurityConfig & JwtAuthFilter]
    U -->|WebSocket STOMP /ws| WS[StompAccessGuard & ChatWsController]
    SC --> C[Web & API Controllers]
    C --> S[Service Layer @Transactional]
    WS --> S
    S --> R[Spring Data JPA Repositories]
    R --> DB[(SQL Server: fashion_chain)]
    S --> CL[Cloudinary CDN]
    S --> GM[Gmail SMTP OTP]
```

---

## 2. Sơ đồ ERD lõi (Database SQL Server — 47 bảng, 85 khóa ngoại)

File khởi tạo chuẩn T-SQL đầy đủ: [`sqlserver_schema.sql`](sqlserver_schema.sql) (mọi cột chuỗi dùng `NVARCHAR` hỗ trợ đầy đủ tiếng Việt).

```mermaid
erDiagram
    branches ||--o{ users : "nhân sự thuộc chi nhánh"
    branches ||--o{ branch_inventory : "tồn kho tại chi nhánh"
    branches ||--o{ orders : "xử lý đơn"
    categories ||--o{ products : "phân loại"
    products ||--o{ product_variants : "màu x size"
    products ||--o{ product_images : "mặt trước / mặt sau"
    product_variants ||--o{ branch_inventory : "số lượng tồn"
    users ||--o{ orders : "đặt hàng"
    orders ||--o{ order_items : "chi tiết đơn"
    orders ||--o{ return_requests : "đổi trả 5 bước"
    users ||--o{ user_saved_vouchers : "lưu mã giảm giá"
    vouchers ||--o{ user_saved_vouchers : "mã được lưu"
    users ||--o{ chat_messages : "hội thoại realtime"
    users ||--o{ notifications : "thông báo realtime"
```

---

## 3. Phân quyền RBAC (4 vai trò chính + Khách vãng lai)

| Vai trò | Phạm vi truy cập | Chức năng chính |
|---|---|---|
| **Khách vãng lai (Guest)** | Storefront công khai | Xem chiến dịch 2027, lọc Nam/Nữ/phong cách/giá, tìm kiếm gợi ý, quick-view, so sánh, giỏ hàng tạm, xem 3 chi nhánh |
| **CUSTOMER** | `/orders/**`, `/cart/**`, `/wishlist/**`, `/chat`, `/api/vouchers/**` | Đặt hàng, lưu mã giảm giá DB, thanh toán VietQR động, theo dõi đơn & đổi trả 5 bước, in hóa đơn, đánh giá, hỏi đáp, chat realtime |
| **STAFF** | `/admin/orders/**`, `/admin/returns/**`, `/admin/inventory/**`, `/admin/chat`, `/admin/stylist`, `/admin/qa` | Xử lý đơn hàng (tự sinh mã vận đơn `GHN-...`), đổi trả, xem tồn kho chi nhánh, lịch hẹn, hỏi đáp, nhận thông báo & chat realtime |
| **BRANCH_MANAGER** | Quyền `STAFF` + `/admin/staff/**`, `/admin/transfers/**` | Quản lý nhân viên chi nhánh, tạo/duyệt điều chuyển kho giữa 3 chi nhánh, nhận cảnh báo tồn kho thấp |
| **ADMIN** | Toàn bộ `/admin/**` | Quản lý 3 chi nhánh, CRUD sản phẩm (mặt trước/sau Cloudinary), danh mục, chiến dịch/lookbook, voucher, nhân sự, xuất CSV doanh thu |

*(Ghi chú mở rộng: Mã nguồn có dự phòng enum `REGION_MANAGER` cho khả năng mở rộng chuỗi nhiều miền về sau; bản vận hành thực tế chuẩn hóa gọn 3 chi nhánh Bắc–Trung–Nam và 4 vai trò trên.)*

---

## 4. Luồng bảo mật JWT & Quên mật khẩu OTP

1. **Đăng nhập (`POST /auth/login` hoặc `/api/auth/login`):**
   - Kiểm tra mật khẩu băm bằng **BCrypt**.
   - Cấp `ACCESS_TOKEN` (15 phút) và `REFRESH_TOKEN` (7 ngày) qua **Cookie `HttpOnly` + `SameSite=Lax`** (chống XSS đọc token) hoặc header `Authorization: Bearer` cho API.
2. **Silent Refresh trong `JwtAuthFilter`:**
   - Khi `ACCESS_TOKEN` hết hạn nhưng còn `REFRESH_TOKEN` hợp lệ trong DB, hệ thống tự làm mới cặp token không làm gián đoạn trải nghiệm người dùng.
3. **Chống CSRF:**
   - Request dùng cookie phải gửi kèm CSRF token (`CookieCsrfTokenRepository`); request API dùng `Bearer` không bị phụ thuộc cookie.
4. **Quên mật khẩu OTP Gmail:**
   - Gửi mã OTP 6 số có thời hạn qua **Gmail SMTP (STARTTLS cổng 587)**, xác thực OTP trước khi cho đặt lại mật khẩu mới.

---

## 5. Luồng WebSocket STOMP Realtime

- **Endpoint:** `/ws` (SockJS + WebSocket thuần `/ws/websocket`). Handshake đi qua `JwtAuthFilter` nên gắn sẵn `Principal` người dùng đã đăng nhập; khách chưa đăng nhập bị từ chối `401`.
- **Kiểm soát phân quyền từng frame (`StompAccessGuard`):**
  - `SEND`: chỉ cho phép gửi vào `/app/**` (chặn client tự đẩy giả mạo lên `/topic/**`).
  - `SUBSCRIBE`:
    - `/user/queue/notifications` & `/user/queue/errors`: chỉ chính chủ nhận.
    - `/topic/chat.{customerId}`: chỉ đúng khách hàng đó hoặc nhân sự (`ADMIN`, `BRANCH_MANAGER`, `STAFF`).
    - `/topic/chat.staff`: chỉ nhân sự (`ADMIN`, `BRANCH_MANAGER`, `STAFF`) nhận toàn bộ tin mới realtime.
- **Đảm bảo tính nhất quán dữ liệu:** Thông báo chỉ phát qua WebSocket sau khi transaction DB `afterCommit()` thành công.

---

## 6. Luồng Upload ảnh Cloudinary CDN (`ImageService`)

1. Kiểm tra `Content-Type` hợp lệ (`JPG`, `PNG`, `WebP`, `GIF`), giới hạn dung lượng (≤ 5MB ảnh, ≤ 30MB video).
2. Kiểm tra **magic bytes thực tế** của file (chặn file đổi đuôi giả mạo).
3. Đẩy lên Cloudinary vào thư mục `fashion-chain/{folder}` với `quality: auto`, `fetch_format: auto`, lưu `secure_url` (`https://res.cloudinary.com/...`) và `public_id` vào SQL Server.
4. Khi cập nhật/xóa ảnh cũ: gọi `cloudinary.uploader().destroy(publicId)` trong `afterCommit()` để tránh mất ảnh nếu DB rollback.
5. Tự động fallback lưu cục bộ `/uploads` nếu chạy môi trường chưa cấu hình key.

---

## 7. Câu hỏi phản biện hay gặp & gợi ý trả lời nhanh

- **Hỏi: Vì sao dùng thêm 7 file `.js` trong khi đề bài là Java?**
  - *Trả lời:* 100% backend và nghiệp vụ viết bằng Java Spring Boot (286 file `.java`). 7 file JS thuần nhỏ phía trình duyệt là bắt buộc của chuẩn web để mở kết nối WebSocket STOMP, cập nhật DOM chat/thông báo realtime và đổi ảnh sản phẩm theo màu mà không phải tải lại trang.
- **Hỏi: Làm sao tránh bán quá số lượng tồn kho khi nhiều người mua cùng lúc?**
  - *Trả lời:* Nghiệp vụ trừ kho chạy trong `@Transactional`, kiểm tra tồn kho theo đúng `chi nhánh × biến thể (màu, size)` và ghi lại toàn bộ biến động vào bảng lịch sử kho (`inventory_transactions`).
- **Hỏi: Thanh toán QR có tự động đối soát ngân hàng không?**
  - *Trả lời:* Hệ thống sinh mã VietQR động đúng tài khoản, đúng số tiền và mã đơn hàng. Ở phạm vi đồ án chưa thuê cổng webhook ngân hàng trả phí (như SePay/Casso), nên khách bấm xác nhận sau khi chuyển khoản và Admin/Nhân viên đối chiếu sao kê để duyệt đơn.
