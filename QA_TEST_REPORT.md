# QA_TEST_REPORT — KIỂM THỬ TOÀN DIỆN HỆ THỐNG NẾP FASHION CHAIN

## 1. Môi trường kiểm thử
- **OS**: Windows 11 (`amd64`)
- **Java**: OpenJDK `21.0.13` LTS (Temurin), target bytecode Java 17 (`pom.xml`)
- **Framework**: Spring Boot `3.3.5`, Spring Data JPA / Hibernate `6.5.3`, Spring Security (Stateless JWT trong HttpOnly Cookie + CSRF), Thymeleaf, Bootstrap 5.3, WebSocket STOMP
- **Build tool**: Apache Maven `3.9.9`
- **Database kiểm thử & demo**: H2 in-memory chế độ tương thích MySQL (`MODE=MySQL`), Flyway tự chạy toàn bộ migration `V1`–`V13` + demo seed `V99`–`V108` (`23 migrations`)
- **Dịch vụ bên ngoài**:
  - **MySQL 8 Live**: Chưa cấu hình kết nối MySQL production trong môi trường hiện tại → **BLOCKED** cho kiểm thử kết nối MySQL thực tế (schema & migration đã xác minh đầy đủ qua H2 `MODE=MySQL` + `ddl-auto: validate`).
  - **Cloudinary Live**: Chưa cấu hình `CLOUDINARY_CLOUD_NAME` / `API_KEY` / `API_SECRET` → **BLOCKED** cho kết nối Cloudinary live; chế độ **Local Fallback (`/uploads`)** và validation magic bytes / dung lượng đã **PASS** qua `ImageServiceTest`.
  - **VNPay Live**: Chưa cấu hình `VNPAY_TMN_CODE` / `HASH_SECRET` → **BLOCKED** cho giao dịch VNPay live; kiến trúc ký HMAC-SHA512, callback và **Demo Mode** đã **PASS** qua `PaymentAndShippingServiceTest`.
- **Trạng thái Git**: Thư mục workspace hiện tại không phải Git repository (`.git` không tồn tại), không push hay ghi đè dữ liệu.

## 2. Kết quả chạy bộ Test tự động (`mvn clean test`)
- **Lần chạy 1 (phát hiện lỗi)**: `Tests run: 202, Failures: 1, Errors: 1, Skipped: 0 — BUILD FAILURE`
  - Phát hiện `BUG-001` (`BranchServiceTest.deactivate_noOpenOrders_ok`) và `BUG-002` (`UiPagesTest.home_showsCategoriesNewestProductsAndBranches`).
- **Lần chạy sau khi sửa lỗi (`BUG-001`, `BUG-002`, `BUG-003`)**:
  - **Tổng số test**: **202** (đã đối chiếu và cập nhật lại số liệu cũ `183` trong `docs/TESTING.md`).
  - **PASS**: **202**
  - **FAIL**: **0**
  - **ERROR**: **0**
  - **SKIPPED**: **0**
  - **Trạng thái build**: **BUILD SUCCESS**

### Các nhóm kiểm thử tự động đã thực thi (39 file test, 202 test cases)
- **Xác thực, JWT, Refresh Rotation, CSRF, RBAC**: `AuthServiceTest`, `JwtServiceTest`, `SecurityIntegrationTest`, `UserSecurityAndPagesIntegrationTest`, `CsrfCookieHttpTest`, `ErrorPagesHttpTest` — **PASS**
- **Danh mục, Sản phẩm, Đồng bộ Màu–Ảnh, Lookbook & Campaign**: `CategoryServiceTest`, `ProductServiceTest`, `ProductFilterTest`, `CatalogPagesTest`, `StorefrontDataTest`, `ColorImageSyncEndToEndTest`, `CampaignAndLookbookTest`, `UiPagesTest` — **PASS**
- **Giỏ hàng, Đặt hàng, Concurrency & Voucher**: `CartServiceTest`, `OrderServiceTest`, `OrderPagesTest`, `OrderSystemComprehensiveTest`, `ConcurrentCheckoutTest`, `VoucherServiceTest`, `PaymentAndShippingServiceTest` — **PASS**
- **Chuỗi 3 Miền – 7 Chi nhánh, Tồn kho & Điều phối theo khoảng cách**: `BranchServiceTest`, `BranchInventoryRepositoryTest`, `InventoryServiceTest`, `RegionAndBranchChainTest`, `StockTransferServiceTest`, `FulfillmentDistanceTransferTest` — **PASS**
- **Wishlist, Review, Đổi trả, Thống kê, Upload & WebSocket**: `WishlistReviewReturnTest`, `StatsServiceTest`, `ImageServiceTest`, `NotificationServiceTest`, `ChatServiceTest`, `RealtimePagesTest`, `StompAccessGuardTest`, `WebSocketIntegrationTest` — **PASS**

## 3. Kết quả kiểm thử E2E trực tiếp trên trình duyệt (`http://localhost:8080`)
1. **Đăng nhập & Xác thực**: **PASS** — Sai mật khẩu hiện thông báo `"Email hoặc mật khẩu không đúng"`; đăng nhập `customer1@fashion.vn` / `123456` thành công, hiển thị đầy đủ header xác thực (`Thông báo`, `Yêu thích`, `Giỏ hàng`, `Tài khoản`, `Đơn mua`).
2. **Đồng bộ Hình ảnh – Màu sắc sản phẩm**: **PASS** — Mở `/products/ao-thun-nu-co-tron`, chuyển màu `Đen` ↔ `Đỏ`: nhãn màu cập nhật tức thì, ảnh chính đổi đúng `ao-thun-nu-co-tron-den-1.jpg` → `ao-thun-nu-co-tron-do-1.jpg`, toàn bộ thumbnail đổi sạch sang bộ ảnh màu mới, không sót ảnh màu cũ.
3. **Giỏ hàng, Checkout, Voucher & Đặt hàng COD**: **PASS** — Thêm 2 sản phẩm màu `Đỏ` size `M` tại `NẾP Sài Gòn – Trung tâm` → `/cart` hiển thị đúng ảnh/màu/size/tồn kho (`438.000 ₫` + ship `30.000 ₫`) → `/orders/checkout` áp dụng voucher `WELCOME10` giảm chính xác `-43.800 ₫` từ backend → tổng còn `424.200 ₫` → đặt đơn COD thành công, tạo mã đơn `FC2612298418`, trạng thái `Chờ xác nhận` / `Chưa thanh toán`.
4. **Admin & Phân quyền RBAC**: **PASS (sau khi sửa `BUG-003`)** — Đăng nhập `admin@fashion.vn` / `123456` xác minh `/admin` (KPI & đơn `FC2612298418` xuất hiện real-time), `/admin/branches` (đủ 3 miền – 7 chi nhánh), `/admin/transfers` (hiển thị phiếu điều chuyển & chính sách khoảng cách), và `/admin/campaigns` (đã sửa lỗi `LazyInitializationException` trên `Lookbook.items`).
5. **Responsive (1280px, 768px, 390px)**: **PASS** — 0 lỗi tràn ngang, 0 lỗi JS console, menu mobile mở/đóng mượt, lưới sản phẩm tự chuyển 4 → 3 → 2 cột sạch sẽ.

## 4. Tổng hợp kết quả QA
| Chỉ số | Số lượng |
|---|---|
| Test tự động (`mvn clean test`) | **202 PASS / 0 FAIL / 0 ERROR / 0 SKIPPED** |
| Kịch bản kiểm thử thủ công & E2E (`TEST_CASES.md`) | **28 PASS / 0 FAIL / 3 BLOCKED** |
| Lỗi phát hiện & đã xử lý (`BUG_REPORT.md`) | **5 lỗi** (`3 HIGH/MEDIUM đã FIXED`, `2 LOW ghi nhận`) |
| Mục bị BLOCKED do thiếu cấu hình hạ tầng ngoài | **3** (MySQL 8 live, Cloudinary live credentials, VNPay live credentials) |
