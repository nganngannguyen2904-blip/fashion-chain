# Thiết kế lại giao diện phong cách sàn TMĐT (đã duyệt: "Chỉ số liệu thật")

## Mục tiêu
Giao diện mua sắm giống Shopee (nền #F5F5F5, thẻ trắng, màu nhấn #EE4D2D, chữ #222/#757575), responsive 375px–1920px,
không làm hỏng route, JWT, WebSocket hiện có.

## Không làm (anti-goal)
Không hiển thị số liệu bịa: giảm giá, sao đánh giá, nhãn Mall/Yêu thích, Flash Sale đếm ngược.
Không chia giỏ theo chi nhánh (trái quy tắc "một đơn một chi nhánh, không tách đơn").

## Thiết kế
- Header: top-bar (chọn chi nhánh gần bạn – cookie FC_BRANCH, chuông WebSocket, kênh quản trị, tài khoản) +
  thanh chính cam (logo, ô tìm kiếm lớn, gợi ý = tên danh mục, giỏ hàng có badge số dòng trong giỏ).
- Trang chủ: carousel 8 cột + 2 banner 4 cột (nội dung thật: tồn kho từng chi nhánh, chat), danh mục ảnh tròn
  (ảnh lấy từ sản phẩm thật của danh mục), "Gợi ý hôm nay" lưới 6 cột desktop / 2 cột mobile.
- Thẻ sản phẩm: ảnh 1:1, tên 2 dòng, giá cam, "Đã bán X" (đơn COMPLETED), "Còn ở n/3 chi nhánh" (tồn kho thật), hover viền cam.
- Chi tiết: 2 cột, nút màu/size, chọn chi nhánh kèm tồn thật, "Thêm vào giỏ" + "Mua ngay" (thêm rồi tới checkout với chi nhánh đó).
- Giỏ: chọn "Lấy hàng tại chi nhánh", mỗi dòng báo còn/hết ở chi nhánh đó; thanh tổng tiền dính đáy.
- Chat nổi góc phải cho khách (dùng lại /app/chat.send, lịch sử qua GET /api/chat).
- Ảnh: Unsplash thật, kiểm tra tải được trước khi ghi data.sql; onerror → ảnh dự phòng nội bộ.

## Thay đổi Java tối thiểu (ngoài templates/static)
Số liệu thẻ sản phẩm, ảnh danh mục, số dòng giỏ, tồn kho theo chi nhánh trong giỏ, "Mua ngay", GET /api/chat.
