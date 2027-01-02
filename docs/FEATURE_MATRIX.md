# Ma trận Kiểm toán & Tính năng Fashion Chain

## 1. Bảng đánh giá trạng thái ban đầu (trước nâng cấp) vs Sau nâng cấp

| STT | Nhóm chức năng | Trước nâng cấp | Sau nâng cấp | Đường dẫn / Thành phần chính |
|-----|----------------|----------------|--------------|------------------------------|
| 1 | Xác thực JWT + Refresh Rotation + CSRF | Hoàn thiện cơ bản (khóa TK chậm tối đa 15p) | **Hoàn thiện + Gia cố** (khóa TK chặn tức thì, quên mật khẩu token SHA-256, đổi mật khẩu thu hồi token) | `SecurityConfig`, `JwtAuthFilter`, `AuthService`, `PasswordResetService` |
| 2 | Giỏ hàng & Tách đơn đa chi nhánh | Hoàn thiện | **Giữ nguyên + Mở rộng** (voucher phân bổ tỷ trọng, giao hàng/Click & Collect, lịch sử kho & trạng thái) | `CartService`, `OrderService`, `ShippingService` |
| 3 | Quản lý người dùng, nhân sự & khách hàng | Chưa có controller dù có rule `/admin/users` | **Hoàn thiện** (`/admin/users`, `/admin/staff`, `/admin/customers`, phân cấp quyền chặt) | `UserAdminController`, `UserService` |
| 4 | Sổ địa chỉ giao hàng | Chưa triển khai | **Hoàn thiện** (CRUD, đặt mặc định, chọn nhanh tại checkout, snapshot vào đơn) | `AddressService`, `ProfileController`, `user_addresses` |
| 5 | Quản lý kho nâng cao & Cảnh báo sắp hết | Chỉ có cập nhật số lượng đơn giản | **Hoàn thiện** (ngưỡng cảnh báo, lọc sắp hết/hết hàng, cảnh báo 1 lần chống spam, ledger bất biến) | `InventoryService`, `InventoryAdminController`, `inventory_transactions` |
| 6 | Điều chuyển hàng giữa các chi nhánh | Chưa triển khai | **Hoàn thiện** (7 trạng thái, xuất/nhận nguyên tử chống cộng kho 2 lần, chênh lệch thực nhận) | `StockTransferService`, `StockTransferAdminController`, `stock_transfers` |
| 7 | Wishlist (Sản phẩm yêu thích) | Chưa triển khai | **Hoàn thiện** (AJAX toggle, đếm số lượng, chuyển vào giỏ, thông báo có hàng trở lại) | `WishlistService`, `WishlistController`, `WishlistApiController` |
| 8 | Mã giảm giá (Voucher) | Chưa triển khai (giảm giá luôn 0₫) | **Hoàn thiện** (CRUD, %/cố định, phạm vi, preview backend, khóa lượt nguyên tử chống race condition) | `VoucherService`, `VoucherAdminController`, `VoucherApiController` |
| 9 | Đánh giá sản phẩm xác thực | Chưa triển khai | **Hoàn thiện** (chỉ khách có đơn COMPLETED, chống trùng, upload ảnh, kiểm duyệt & phản hồi) | `ReviewService`, `ShopController`, `ReviewAdminController` |
| 10 | Nhiều ảnh sản phẩm & Size Guide | Chỉ có 1 ảnh, chưa có Size Guide | **Hoàn thiện** (`product_images`, gallery + zoom + hover swap, Size Guide theo 4 loại trang phục) | `ProductService`, `ProductAdminController`, `shop/detail.html` |
| 11 | Đổi trả hàng & Hoàn kho có kiểm soát | Chưa triển khai | **Hoàn thiện** (gửi yêu cầu không tự cộng kho; chỉ cộng kho khi xác nhận nhận hàng thực tế) | `ReturnService`, `OrderController`, `ReturnAdminController` |
| 12 | Thanh toán mở rộng (COD + VNPay) | Chỉ có COD | **Hoàn thiện kiến trúc** (`PaymentGateway`, `VnPayPaymentGateway` HMAC-SHA512 + Demo Mode minh bạch) | `PaymentService`, `PaymentController` |
| 13 | Real-time WebSocket, Chat & Thông báo | Có cơ bản | **Nâng cấp** (phân loại thông báo, đọc từng tin, trang `/notifications`, đánh dấu đọc chat) | `NotificationService`, `ChatService`, `StompAccessGuard` |
| 14 | Dashboard & Báo cáo phân quyền | 2 biểu đồ cơ bản | **Nâng cấp toàn diện** (6 biểu đồ Chart.js, KPI doanh thu thuần, bán chạy/chậm, lọc ngày/năm/chi nhánh) | `StatsService`, `DashboardController`, `admin/dashboard.html` |
| 15 | Giao diện Storefront & Admin riêng biệt | Giao diện cam Shopee, Admin chung navbar | **Thiết kế lại hoàn toàn** (Editorial Minimalist Luxury + Dark Sidebar Admin Shell, responsive) | `app.css`, `layout/base.html`, `layout/admin.html` |
| 16 | Migration & Tách Test DB | `DROP TABLE` thủ công, test chạy chung DB dev | **Hoàn thiện** (Flyway `V1`–`V6`, H2 MySQL-mode tách biệt cho `mvn test`) | `db/migration/`, `src/test/resources/application.yml` |
