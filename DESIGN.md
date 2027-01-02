# Thiết kế NẾP

Token và component nằm ở `src/main/resources/static/css/app.css`. File này chỉ ghi quy ước mà CSS không tự nói được.

## Màu
- Nền trắng, chữ mực `#17161A`. Ảnh sản phẩm là phần có màu.
- **Vàng nghệ `#F5B021` chỉ dành cho hero và nút mua hàng** (`.btn-accent`: Mua ngay, Thanh toán, Đặt hàng). Nút khác dùng `.btn-dark` hoặc `.btn-outline-dark`.
- Xanh rêu `#3F5B46`: còn hàng, thành công. Đỏ `#C22F2B`: giá giảm, lỗi, hết hàng.

## Chữ
Bricolage Grotesque cho tiêu đề (`.section-heading`, `.font-display`), Be Vietnam Pro cho phần còn lại. Không đặt dòng chữ in hoa nhỏ phía trên tiêu đề. Chữ chức năng không nhỏ hơn 11px.

## Bố cục
- Bo góc 4px, thẻ sản phẩm không viền, ảnh tỷ lệ 4:5. Khung `.section-card` chỉ dùng cho biểu mẫu và đơn hàng.
- Trang chi tiết trên điện thoại: nút mua nằm cố định ở đáy (`.buy-actions`).

## Chuyển động
Chỉ có `motion.js`, chạy ở trang khách: cuộn mượt Lenis, ảnh hero mở theo nếp gấp, ảnh dưới màn hình đầu mở dần. Trang thanh toán và quản trị không có chuyển động. Bật giảm chuyển động thì tắt hết.
