# Fashion Chain — Thiết kế (đã duyệt 2026-12-19)

## Mục đích
Đồ án môn học: website bán quần áo cho chuỗi nhiều chi nhánh. Nộp: source GitHub, `schema.sql` + `data.sql`, tài liệu `.docx` (kiến trúc, từng chức năng có sequence diagram + giải thích code + mô tả giao diện, hướng dẫn setup, phụ lục prompt AI).

## Mục tiêu
- 4 role: ADMIN (toàn chuỗi), BRANCH_MANAGER, STAFF (theo `branch_id`), CUSTOMER.
- Tồn kho theo biến thể (màu/size) tại từng chi nhánh.
- JWT access (15') trong cookie HttpOnly cho Thymeleaf + header Bearer cho API, cùng một filter. Refresh token 7 ngày lưu DB, rotate khi refresh, revoke khi logout.
- Cloudinary: 1 ảnh chính/sản phẩm, avatar người dùng.
- Giỏ hàng (DB, chỉ user đăng nhập), checkout COD, thống kê doanh thu theo chi nhánh (Chart.js).
- WebSocket STOMP/SockJS: chat khách ↔ nhân viên, thông báo đổi trạng thái đơn.

## Ngoài phạm vi
Thanh toán online, giỏ khách vãng lai, **tách đơn nhiều chi nhánh**, nhiều ảnh/sản phẩm, voucher, email.

## Quyết định
| Vấn đề | Quyết định |
|---|---|
| Role | Cột enum `users.role`, 1 role/user |
| Phân bổ chi nhánh | Chi nhánh khách chọn → nếu không chọn, chi nhánh đầu tiên đủ **toàn bộ** giỏ. Không chi nhánh nào đủ → báo lỗi liệt kê món thiếu. 1 đơn = 1 chi nhánh |
| Trừ kho | `UPDATE branch_inventory SET quantity = quantity - :q WHERE branch_id=:b AND variant_id=:v AND quantity >= :q`; 0 dòng → rollback |
| Trạng thái | PENDING → CONFIRMED → SHIPPING → COMPLETED; CANCELLED hoàn kho (chỉ từ PENDING/CONFIRMED) |
| Phạm vi dữ liệu | Manager/Staff chỉ thấy đơn/kho của branch mình, lọc ở Service |
| DTO | `record` + `static from()` viết tay |
| DB | MySQL 8, schema viết tay, `ddl-auto: validate`, import thủ công |
| WS | Handshake xác thực bằng cookie JWT; `/user/queue/notifications`; chat `/app/chat.send` → `/topic/chat.{customerId}` |

## Phương án đã cân nhắc
- Phân bổ: (a) 1 chi nhánh/đơn — **chọn**, đơn giản cho xử lý đơn & thống kê; (b) tách theo từng món — bỏ, thêm ~30% khối lượng Phase 4.
- Role: enum cột — **chọn**; bảng roles nhiều-nhiều — bỏ, thừa với 4 role cố định.

## ERD, kiến trúc, cấu trúc thư mục
Xem `docs/diagrams/*.mmd` (tạo ở Phase 1) — nội dung như bản đã duyệt trong hội thoại.

## Phases
1 DB & Entities · 2 Security JWT · 3 Cloudinary + sản phẩm/chi nhánh/kho · 4 Giỏ/Đơn/Thống kê · 5 WebSocket · 6 Hoàn thiện giao diện · 7 Tài liệu .docx + README.
