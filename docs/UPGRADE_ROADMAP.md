# Lộ trình Nâng cấp Fashion Chain (10 Giai đoạn)

| Phase | Mục tiêu | Trạng thái | Kết quả chính |
|-------|----------|------------|---------------|
| Phase 1 | Kiểm toán toàn bộ mã nguồn, DB, test, bảo mật | Hoàn thành | Xác định đầy đủ lỗ hổng, phần thiếu và khóa nguyên tắc tách đơn đa chi nhánh |
| Phase 2 | Flyway Migration (`V1`–`V6`), tách dev/test/prod, gia cố Security & ImageService | Hoàn thành | H2 MySQL-mode cho test, kiểm tra magic bytes file ảnh, xóa Cloudinary `afterCommit`, khóa user chặn tức thì |
| Phase 3 | Thiết kế lại toàn bộ Storefront & Admin UI | Hoàn thành | Design System Editorial (`#F8F7F4`, Olive `#4F5A46`, Playfair Display + Be Vietnam Pro), 4:5 cards, Dark Sidebar Admin |
| Phase 4 | Quản lý người dùng, nhân sự phân cấp, sổ địa chỉ & quên mật khẩu | Hoàn thành | `/admin/users`, `/admin/staff`, `/admin/customers`, `AddressService`, `PasswordResetService` |
| Phase 5 | Quản lý kho nâng cao, lịch sử kho, điều chuyển chi nhánh, cảnh báo sắp hết | Hoàn thành | `inventory_transactions`, `StockTransferService` nguyên tử chống cộng lặp, cảnh báo 1 lần |
| Phase 6 | Wishlist, Voucher, Review xác thực, Nhiều ảnh sản phẩm, Size Guide | Hoàn thành | Đầy đủ backend + DB + UI + kiểm thử đồng thời voucher |
| Phase 7 | Đơn hàng nâng cao, Timeline trạng thái, Đổi trả, Click & Collect, Payment & Shipping | Hoàn thành | `OrderStatusHistory`, `ReturnService`, `ShippingService`, `PaymentService` + `VnPayPaymentGateway` |
| Phase 8 | Nâng cấp WebSocket, Chat & Thông báo | Hoàn thành | Loại thông báo, đánh dấu đọc từng tin/chat, trang lịch sử `/notifications` |
| Phase 9 | Nâng cấp Dashboard & Báo cáo theo vai trò | Hoàn thành | 6 biểu đồ Chart.js, công thức doanh thu thuần, bán chạy/chậm, bộ lọc ngày/năm/chi nhánh |
| Phase 10 | Kiểm thử toàn diện & Hoàn thiện tài liệu, biểu đồ | Hoàn thành | 171/171 test pass (`mvn clean test`), đầy đủ tài liệu & 7 biểu đồ Mermaid |
