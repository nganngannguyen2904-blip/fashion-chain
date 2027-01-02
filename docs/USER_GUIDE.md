# Hướng dẫn Sử dụng & Kịch bản Trình diễn Hội đồng

## 1. Luồng Khách hàng (Storefront — `customer1@fashion.vn` / `123456`)
1. **Trang chủ & Khám phá**: Xem Hero Editorial, mã giảm giá hiện có (nhấn *Sao chép* `WELCOME10`), danh mục thời trang, sản phẩm mới & bán chạy, hệ thống 3 chi nhánh.
2. **Tìm kiếm & Lọc thông minh**: Gõ `"Blazer"` trên ô tìm kiếm để xem gợi ý trực tiếp; vào `/products` lọc theo chi nhánh còn hàng, khoảng giá, size, màu, sản phẩm đang giảm giá và sắp xếp.
3. **Chi tiết sản phẩm**: Mở `/products/ao-thun-basic-cotton` → phóng to ảnh, mở modal *Hướng dẫn chọn size*, xem tồn kho thực tế của từng màu/size tại Hà Nội, Đà Nẵng và TP.HCM.
4. **Wishlist & Giỏ hàng đa chi nhánh**:
   - Thả tim sản phẩm vào `/wishlist`, chuyển sang giỏ hàng.
   - Thêm 2 sản phẩm từ **2 chi nhánh khác nhau** vào giỏ → mở `/cart` thấy giỏ tự phân nhóm theo từng chi nhánh và hiển thị `"2 đơn"`.
5. **Checkout thông minh**:
   - Chọn địa chỉ đã lưu, thử chuyển giữa *Giao hàng tiêu chuẩn* / *Giao hàng nhanh* / *Click & Collect (Nhận tại cửa hàng - 0₫)*.
   - Nhập mã `WELCOME10` nhấn *Áp dụng* → xem mức giảm tính từ backend.
   - Đặt hàng bằng **COD** hoặc **VNPay (Demo Mode)** → hệ thống tạo 2 đơn riêng cho 2 chi nhánh, trừ kho và gửi thông báo WebSocket ngay lập tức tới nhân viên từng chi nhánh!
6. **Theo dõi đơn, Đổi trả & Đánh giá**:
   - Xem timeline trạng thái trên `/orders/{id}`, gửi yêu cầu đổi trả trên đơn đã hoàn tất (`/orders/1`), viết đánh giá sản phẩm đã mua, nhắn tin real-time với nhân viên ở nút *Chat* góc dưới phải.

## 2. Luồng Quản trị Chuỗi (`admin@fashion.vn` / `123456`)
1. **Dashboard toàn chuỗi (`/admin`)**: Lọc theo năm/khoảng ngày/chi nhánh, trình diễn 6 biểu đồ Chart.js (tháng, ngày, năm, so sánh chi nhánh, danh mục, tỷ lệ trạng thái), top bán chạy, bán chậm, cảnh báo sắp hết hàng.
2. **Điều chuyển kho giữa chi nhánh (`/admin/transfers`)**:
   - Mở phiếu `TF2612180001` (TP.HCM → Hà Nội): ADMIN nhấn *Duyệt phiếu* → *Xác nhận xuất kho* (trừ kho TP.HCM + ghi ledger `TRANSFER_OUT`) → *Xác nhận nhận hàng* (cộng kho Hà Nội + ghi ledger `TRANSFER_IN`).
   - Mở `/admin/inventory/transactions` để kiểm chứng toàn bộ lịch sử biến động kho bất biến.
3. **Quản lý sản phẩm & Nhiều ảnh (`/admin/products/1/edit`)**: Tải thêm ảnh thư viện, chọn ảnh chính, chỉnh giá gốc/khuyến mãi và chất liệu.
4. **Quản lý nhân sự & phân quyền**: Đăng nhập `manager.hn@fashion.vn` để chứng minh Quản lý Hà Nội chỉ thấy đơn, tồn kho, nhân viên (`/admin/staff`) của Hà Nội và bị chặn `403` khi truy cập `/admin/users`, `/admin/branches` hoặc kho TP.HCM.
5. **Xử lý đổi trả & Hoàn kho (`/admin/returns`)**: Duyệt yêu cầu → Xác nhận nhận hàng hoàn → Xác nhận nhập lại tồn kho → Hoàn tiền.
