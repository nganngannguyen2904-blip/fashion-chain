# Kiểm thử Hệ thống Fashion Chain

## 1. Môi trường Test tách biệt
- Cấu hình tại `src/test/resources/application.yml` sử dụng **H2 in-memory ở chế độ tương thích MySQL (`MODE=MySQL`)**.
- Flyway tự chạy toàn bộ migration `V1`–`V14` cùng dữ liệu seed kiểm thử (`V99__seed_data.sql`) trước khi Hibernate thực thi `ddl-auto: validate`.
- Hoàn toàn không ảnh hưởng tới CSDL MySQL phát triển.

## 2. Các nhóm kiểm thử đã triển khai (212 test — 0 lỗi)

### Unit & Service Tests
- `AuthServiceTest`, `JwtServiceTest`, `SlugUtilTest`
- `UserServiceTest`, `BranchServiceTest`, `CategoryServiceTest`, `ProductServiceTest`
- `CartServiceTest`, `OrderServiceTest`, `InventoryServiceTest`, `StatsServiceTest`
- `ImageServiceTest` (bao gồm test từ chối file giả mạo magic bytes, vượt 5MB, chưa cấu hình Cloudinary)
- `VoucherServiceTest`, `StockTransferServiceTest`, `WishlistReviewReturnTest`, `PaymentAndShippingServiceTest`
- `NotificationServiceTest`, `ChatServiceTest`, `BranchInventoryRepositoryTest`

### Concurrency & Transaction Rollback Tests
- `ConcurrentCheckoutTest`: 2 khách cùng mua sản phẩm cuối cùng → đúng 1 thành công, tồn kho = 0, người thua rollback giỏ hàng.
- `VoucherServiceTest.concurrentCheckout_sameSingleUseVoucher_onlyOneSucceeds`: 2 khách cùng dùng voucher `maxUses=1` → đúng 1 thành công, `used_count = 1`.
- `StockTransferServiceTest.fullWorkflow_andConcurrentReceive_neverDoubleAddsStock`: 2 request cùng xác nhận nhận 1 phiếu điều chuyển `IN_TRANSIT` → chỉ 1 thành công, không cộng kho 2 lần.
- `OrderServiceTest.checkout_oneBranchRanOut_rollsBackEverything`: 1 chi nhánh thiếu hàng → rollback toàn bộ đơn & kho của mọi chi nhánh trong giỏ.

### Security, WebSocket & Integration Tests
- `SecurityIntegrationTest`: Login/Register/Refresh rotation/Logout/CSRF/Bearer/RBAC.
- `UserSecurityAndPagesIntegrationTest`: Tài khoản bị khóa chặn tức thì, CUSTOMER không thể tạo nhân viên, BRANCH_MANAGER không thể nâng quyền hoặc gán chéo chi nhánh, STAFF bị chặn `403` ở các module chỉ dành cho ADMIN, render 200 OK toàn bộ trang mới.
- `StompAccessGuardTest` & `WebSocketIntegrationTest`: Chặn khách subscribe hội thoại người khác và kênh nhân viên.
- `CatalogPagesTest`, `OrderPagesTest`, `ProductFilterTest`, `RealtimePagesTest`, `StorefrontDataTest`, `UiPagesTest`, `CsrfCookieHttpTest`, `ErrorPagesHttpTest`.

## 3. Lệnh chạy kiểm thử
```powershell
mvn clean test
```
Kết quả xác nhận thực tế: **Tests run: 212, Failures: 0, Errors: 0, Skipped: 0 — BUILD SUCCESS**.
