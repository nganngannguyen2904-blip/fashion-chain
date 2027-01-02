# BÁO CÁO HỆ THỐNG ĐẶT HÀNG ONLINE — NẾP FASHION CHAIN

Ngày hoàn thành: 29/12/2026  
Phạm vi: Kiểm tra, nâng cấp và hoàn thiện toàn bộ luồng đặt hàng Online (Giỏ hàng → Địa chỉ → Chi nhánh & Tồn kho → Voucher → Phí vận chuyển → Thanh toán → Xác nhận đơn → My Orders & Admin xử lý đơn) trên source code gốc của **NẾP (Fashion Chain)**.

---

## 1. Các chức năng đã có từ trước (tận dụng & giữ nguyên)

- **Giỏ hàng (`CartService`, `CartController`, `templates/cart/index.html`):** Lưu DB theo tài khoản khách hàng, phân nhóm theo chi nhánh lấy hàng, kiểm tra tồn kho thực tế theo từng biến thể (màu/size) tại từng chi nhánh, tăng/giảm số lượng theo tồn kho, đổi chi nhánh trên từng dòng hàng, xóa sản phẩm.
- **Sổ địa chỉ (`AddressService`, `UserAddress`, `ProfileController`):** CRUD địa chỉ theo `user_id` (chống truy cập địa chỉ người khác), chọn địa chỉ mặc định.
- **Chuỗi chi nhánh & Tồn kho nguyên tử (`StoreBranch`, `BranchInventory`, `OrderService.checkout`, `InventoryService`):**
  - 3 chi nhánh đang hoạt động (Hà Nội, Đà Nẵng, TP.HCM).
  - Tách đơn tự động theo từng chi nhánh khi đặt hàng.
  - Trừ kho nguyên tử qua `BranchInventoryRepository.decreaseStock` (chống bán vượt tồn khi nhiều đơn đặt đồng thời — kiểm chứng bằng `ConcurrentCheckoutTest`).
  - Hoàn tồn kho nguyên tử khi hủy đơn và ghi lịch sử biến động kho `InventoryTransaction`.
- **Thanh toán (`PaymentService`, `CodPaymentGateway`, `VnPayPaymentGateway`, `PaymentController`):** Hỗ trợ COD và VNPay (sandbox/demo khi chưa cấu hình khóa thật, kiểm tra chữ ký backend khi có khóa live, cho phép thanh toán lại khi thất bại và chặn khi đã hủy).
- **Quản lý đơn hàng Admin & Chi nhánh (`OrderAdminController`, `BranchScope`):** Phân quyền chặt chẽ ở backend: `ADMIN` toàn chuỗi, `BRANCH_MANAGER` & `STAFF` chỉ xử lý đơn thuộc chi nhánh mình, kiểm tra bước chuyển trạng thái hợp lệ (không nhảy cóc), lưu lịch sử `OrderStatusHistory` và thông báo realtime qua WebSocket.

---

## 2. Các chức năng đã nâng cấp

1. **Hệ thống Voucher (`DiscountType`, `VoucherScope`, `Voucher`, `VoucherService`, `V11__voucher_freeship_and_branch_scope.sql`):**
   - Bổ sung loại giảm giá **`FREESHIP`** (miễn phí vận chuyển có giới hạn giảm tối đa, tự động từ chối nếu đơn đã được miễn phí ship hoặc chọn Nhận tại cửa hàng).
   - Bổ sung phạm vi áp dụng **`BRANCH`** (voucher chỉ áp dụng cho chi nhánh cụ thể).
   - Giữ cơ chế khóa lượt dùng nguyên tử `incrementUsedCountIfAvailable` chống vượt giới hạn khi đặt hàng đồng thời.
   - Bổ sung nút **Gỡ mã giảm giá** trực tiếp trên giao diện Checkout.
2. **Trang Checkout (`templates/order/checkout.html`):**
   - Thay dropdown địa chỉ đơn giản bằng giao diện **Thẻ địa chỉ (Address Cards)** trực quan (hiển thị tên, SĐT, địa chỉ, nhãn Mặc định, bấm chọn để điền tự động).
   - Hiển thị rõ ảnh đúng màu của từng biến thể trong giỏ, phí vận chuyển ước tính minh bạch, và nút gỡ voucher.
3. **Trang Xác nhận đặt hàng & Chi tiết đơn (`templates/order/detail.html`, `templates/admin/orders/detail.html`):**
   - Bổ sung thẻ **Order Success Confirmation** khi vừa đặt xong (`?placed`) kèm mã đơn, chi nhánh xử lý, nút "Đơn hàng của tôi" và "Tiếp tục mua sắm".
   - Bổ sung **thanh tiến trình 5 bước trực quan** tự thích ứng cho cả **Giao tận nơi** (`Chờ xác nhận → Đã xác nhận → Đang chuẩn bị → Đang giao hàng → Hoàn thành`) và **Nhận tại cửa hàng** (`Chờ xác nhận → Đã xác nhận → Đang chuẩn bị → Sẵn sàng nhận → Đã nhận hàng`).
   - Hiển thị **ảnh màu snapshot + mã SKU** đã lưu bất biến trong `order_items`.
4. **Trang My Orders (`templates/order/list.html`, `OrderController`):**
   - Bổ sung đầy đủ các **tab lọc trạng thái** (`Tất cả`, `Chờ xác nhận`, `Đã xác nhận`, `Đang chuẩn bị`, `Đang giao`, `Đã giao`, `Hoàn tất`, `Đã hủy`, `Đổi / Trả hàng`).
   - Bổ sung nút **Mua lại (`POST /orders/{id}/reorder`)** thêm lại sản phẩm còn hàng từ đơn cũ vào giỏ.

---

## 3. Các chức năng mới

- **Thêm địa chỉ mới ngay tại Checkout (`AddressApiController` — `POST /api/addresses` + Modal `#newAddressModal`):** Khách hàng thêm địa chỉ mới (Tỉnh/Thành phố, Phường/Xã, địa chỉ cụ thể, đặt mặc định) ngay trong trang Checkout mà không bị mất dữ liệu đang nhập.
- **Snapshot ảnh biến thể màu & SKU vào `order_items` (`V10__order_item_snapshot_image.sql`):** Đảm bảo đơn hàng cũ không bị đổi hình ảnh khi Admin chỉnh sửa sản phẩm về sau.
- **Mã mẫu `FREESHIP` (`V106__demo_freeship_voucher.sql`):** Giảm tối đa 50.000 ₫ phí vận chuyển cho đơn từ 200.000 ₫.

---

## 4. Entity, Database, API/Controller & Template đã thêm / chỉnh sửa

- **Migrations mới:**
  - `src/main/resources/db/migration/V10__order_item_snapshot_image.sql` (`order_items.image_url`, `order_items.sku`)
  - `src/main/resources/db/migration/V11__voucher_freeship_and_branch_scope.sql` (mở rộng `chk_voucher_type` thêm `FREESHIP`, `chk_voucher_scope` thêm `BRANCH`)
  - `src/main/resources/db/demo/V106__demo_freeship_voucher.sql`
- **Entity / Enum / Repository:**
  - `DiscountType.java` (+`FREESHIP`), `VoucherScope.java` (+`BRANCH`), `Voucher.java` (+`calculateShippingDiscount`), `OrderItem.java` (+`imageUrl`, `sku`), `OrderRepository.java` (+`findByUserIdAndStatusOrderByCreatedAtDesc`).
- **Service / Controller / Security:**
  - `VoucherService.java`, `OrderService.java`, `OrderController.java`, `AddressApiController.java` (mới), `SecurityConfig.java` (+`/api/addresses/**` cho `CUSTOMER`).
- **Templates:**
  - `templates/order/checkout.html`, `templates/order/detail.html`, `templates/order/list.html`, `templates/admin/orders/detail.html`, `templates/cart/index.html`.

---

## 5. Quy tắc nghiệp vụ cốt lõi

- **Tính Voucher (Backend quyết định 100%):**
  - Kiểm tra tồn tại, trạng thái `active`, khung giờ `startAt..endAt`, `maxUses`, `perUserLimit`, `minOrderAmount`, phạm vi (`ALL` / `CATEGORY` / `PRODUCT` / `BRANCH`).
  - `PERCENT` / `FIXED`: tính trên tổng tiền hàng đủ điều kiện, không vượt `maxDiscount` và không vượt tiền hàng.
  - `FREESHIP`: tính trên tổng phí vận chuyển, không vượt `discountValue`, `maxDiscount` và không vượt phí ship thực tế.
  - Công thức: `Tổng thanh toán = Tổng tiền hàng + Phí vận chuyển - Giảm giá voucher` (luôn `>= 0`).
- **Lựa chọn chi nhánh & Tồn kho:**
  - Mỗi dòng giỏ hàng gắn với 1 chi nhánh có tồn kho thật `>= số lượng mua`.
  - Nhận tại cửa hàng (`PICKUP`): miễn phí vận chuyển (`0 ₫`), địa chỉ đơn tự ghi nhận địa chỉ chi nhánh nhận hàng.
  - Giao tận nơi (`STANDARD` / `EXPRESS`): phí vận chuyển ước tính lấy từ cấu hình `application.yml` (`app.shipping.standard-fee=30000`, `express-fee=50000`, `free-threshold=500000` cho mỗi đơn chi nhánh).
- **Thanh toán & Trạng thái:**
  - `COD`: tạo đơn `PENDING` + `UNPAID`; khi giao hoàn tất nhân viên xác nhận đã thu tiền.
  - `VNPay`: chuyển hướng cổng thanh toán (sandbox hoặc trang demo nội bộ khi chưa cấu hình `VNPAY_TMN_CODE`/`VNPAY_HASH_SECRET`), xác thực kết quả tại backend, không tin tưởng URL frontend.

---

## 6. Kết quả kiểm thử (197/197 bài test PASS)

| Nhóm kiểm thử | Bài test thực thi | Kết quả |
|---|---|---|
| Thêm địa chỉ mới ngay tại Checkout & bảo vệ quyền `CUSTOMER` | `OrderSystemComprehensiveTest.checkout_addNewAddressViaApi_customerAllowedStaffForbidden` | **PASS** |
| Voucher `FREESHIP` (giảm phí ship & từ chối khi `PICKUP`) | `OrderSystemComprehensiveTest.freeshipVoucher_discountsShippingFeeAndRejectsWhenPickup` | **PASS** |
| Voucher theo chi nhánh (`VoucherScope.BRANCH`) | `OrderSystemComprehensiveTest.branchScopedVoucher_appliesOnlyToAssignedBranch` | **PASS** |
| Voucher hợp lệ, hết hạn, dưới mức tối thiểu, vượt lượt | `VoucherServiceTest` | **PASS** |
| Giao tận nơi, Nhận tại cửa hàng (`PICKUP`), kiểm tra phí ship | `OrderPagesTest`, `PaymentAndShippingTest` | **PASS** |
| Chọn đúng màu/size, ảnh Checkout & snapshot bất biến `OrderItem` | `ColorImageSyncEndToEndTest` | **PASS** |
| COD, VNPay retry/cancel & chặn người khác thanh toán | `OrderPagesTest.vnpayOrder_canBePaidAgain_onlyByOwner_andNotAfterCancel` | **PASS** |
| Hủy đơn & hoàn tồn kho đúng 1 lần | `OrderPagesTest.customer_cartCheckoutAndCancel`, `OrderServiceTest` | **PASS** |
| Đặt hàng đồng thời chống bán vượt tồn | `ConcurrentCheckoutTest` | **PASS** |
| Khách không xem được đơn người khác (404); Staff/Manager bị giới hạn theo chi nhánh (403) | `OrderPagesTest`, `SecurityIntegrationTest` | **PASS** |
| My Orders tab trạng thái & Mua lại (`reorder`) | `OrderSystemComprehensiveTest.myOrders_statusTabsAndReorder_workCleanly` | **PASS** |

---

## 7. Các phần chưa triển khai / Phụ thuộc dịch vụ ngoài

| Hạng mục | Trạng thái | Ghi chú |
|---|---|---|
| Chọn một phần sản phẩm (checkbox chọn món) trong giỏ hàng | **NOT IMPLEMENTED** | Hiện tại checkout thanh toán toàn bộ sản phẩm hợp lệ trong giỏ (phân nhóm theo chi nhánh); có thể mở rộng thêm checkbox chọn dòng ở giai đoạn tiếp theo |
| Tích hợp API đơn vị vận chuyển thực tế (GHN/GHTK) & định tuyến khoảng cách GPS | **BLOCKED** | Chưa có API key đơn vị vận chuyển; đang dùng bảng phí cấu hình minh bạch trong `application.yml` và ghi rõ là "Phí vận chuyển ước tính" |
| VNPay Live Sandbox thật | **BLOCKED** | Chưa điền `VNPAY_TMN_CODE` & `VNPAY_HASH_SECRET` trong `application-local.yml`; hiện chạy ở chế độ mô phỏng an toàn có đủ luồng thành công/thất bại/thử lại |
