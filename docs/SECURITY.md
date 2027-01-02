# Bảo mật Hệ thống Fashion Chain

## 1. Xác thực & Phiên đăng nhập
- **JWT Access Token** ký HMAC-SHA256 (`app.jwt.secret` tối thiểu 32 byte Base64, không commit vào Git), lưu trong cookie `HttpOnly`, `SameSite=Lax`, tự động bật `Secure` khi chạy profile `prod` (HTTPS).
- **Refresh Token Rotation**: DB chỉ lưu mã băm `SHA-256` (`refresh_tokens.token`). Mỗi lần làm mới sẽ thu hồi token cũ và cấp cặp mới; dùng lại token cũ bị từ chối `401`.
- **Khóa tài khoản tức thì**: `JwtAuthFilter` xác minh `userRepository.existsByIdAndEnabledTrue(user.id())` trên mỗi request, khóa tài khoản có hiệu lực ngay lập tức.
- **Quên mật khẩu**: Token đặt lại mật khẩu có thời hạn 30 phút, chỉ dùng một lần và chỉ lưu mã băm `SHA-256` trong `password_reset_tokens`.

## 2. Phân quyền RBAC & Phạm vi chi nhánh
- Không bao giờ tin tưởng `userId`, `role` hay `branchId` do trình duyệt gửi lên; mọi thao tác đều lấy danh tính từ `SecurityContext` (`@AuthenticationPrincipal AppUserDetails`).
- `ADMIN`: Quản trị toàn hệ thống và toàn chuỗi.
- `BRANCH_MANAGER`: Chỉ xem/sửa tồn kho, đơn hàng, đổi trả, phiếu điều chuyển liên quan chi nhánh mình; chỉ quản lý tài khoản `STAFF` thuộc đúng chi nhánh mình (`/admin/staff`), không được tạo/sửa `ADMIN` hoặc chuyển nhân viên sang chi nhánh khác.
- `STAFF`: Xem tồn kho (read-only), xử lý đơn hàng, đổi trả và chat khách hàng thuộc chi nhánh mình; bị chặn `403` với tất cả route quản trị danh mục/chi nhánh/voucher/nhân sự/điều chuyển.
- `CUSTOMER`: Chỉ truy cập giỏ hàng, đơn hàng, địa chỉ, wishlist, đánh giá và hội thoại chat của chính mình. Truy cập đơn người khác trả `404` (chống IDOR).

## 3. Phòng chống lỗ hổng phổ biến
- **CSRF**: `CookieCsrfTokenRepository` cho toàn bộ form web và `fetch()` dùng cookie; header `X-XSRF-TOKEN`.
- **SQL Injection**: 100% truy vấn dùng Spring Data JPA / JPQL có tham số ràng buộc.
- **XSS**: Thymeleaf tự động escape `th:text`; JS client escape dữ liệu động trước khi render.
- **Upload file nguy hiểm**: `ImageService` kiểm tra đồng thời Content-Type whitelist, giới hạn 5MB và **magic bytes thực tế** (JPEG/PNG/GIF/WebP), từ chối file giả mạo phần mở rộng; xóa ảnh cũ trì hoãn tới `afterCommit()`.
- **WebSocket Unauthorized Subscription**: `StompAccessGuard` chặn mọi `SEND` ngoài `/app/**` và chặn `SUBSCRIBE` vào `/topic/chat.{otherId}` hoặc `/topic/chat.staff` từ khách hàng.
- **Race Conditions**: Atomic SQL update cho trừ kho (`decreaseStock`), tăng lượt dùng voucher (`incrementUsedCountIfAvailable`) và chuyển trạng thái điều chuyển (`transitionStatus`).
