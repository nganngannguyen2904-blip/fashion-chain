# NẾP

> Suy ra từ code và yêu cầu nâng cấp ngày 22/12/2026, chưa qua phỏng vấn chủ shop. Chỗ nào sai thì sửa thẳng ở đây.

## Sản phẩm
Web bán quần áo mặc hằng ngày của một chuỗi cửa hàng (Hà Nội, Đà Nẵng, TP.HCM). Mỗi biến thể màu và size có tồn kho riêng ở từng chi nhánh. Một lần thanh toán tạo mỗi chi nhánh một đơn.

## Users
- **Khách mua trên điện thoại**: muốn biết nhanh màu này trông thế nào, còn size mình không, tổng tiền bao nhiêu.
- **Khách muốn thử trước**: xem chi nhánh gần nhà còn hàng rồi ghé lấy.
- **Quản lý và nhân viên**: cập nhật kho, đơn, đổi trả, ảnh theo màu.

## Nguyên tắc
1. Ảnh, màu, size, giá và tồn kho luôn khớp nhau. Sai một thứ là khách mất tin.
2. Chỉ hiện số liệu thật (đã bán, đánh giá, tồn kho). Không đếm ngược giả, không khan hiếm giả.
3. Mỗi màn hình có một việc chính và một nút nổi bật.
4. Viết như người bán hàng nói chuyện: xưng "cửa hàng", gọi "bạn", không dùng từ kỹ thuật.

## Khả năng tiếp cận
Mục tiêu WCAG 2.1 AA, dùng được bằng bàn phím, tôn trọng `prefers-reduced-motion`.
