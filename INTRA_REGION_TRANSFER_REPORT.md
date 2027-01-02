# BÁO CÁO NGHIỆP VỤ ĐIỀU PHỐI & ĐIỀU CHUYỂN HÀNG THEO KHOẢNG CÁCH THỰC TẾ — NẾP FASHION CHAIN

Ngày hoàn thành: 29/12/2026  
Phạm vi: Triển khai hệ thống điều phối hàng giữa các chi nhánh dựa trên **Khu vực điều phối (Fulfillment Zone)**, **Khoảng cách ước tính theo tuyến đường**, **Thời gian vận chuyển dự kiến**, **Chính sách ngưỡng do Admin cấu hình** và **Phê duyệt ngoại lệ (ADMIN)** — tách bạch hoàn toàn khỏi phân cấp quản lý 3 Miền.

---

## 1. Nguyên tắc điều phối đã áp dụng

- **3 Miền (`NORTH`, `CENTRAL`, `SOUTH`)** chỉ phục vụ phân cấp quản lý (`ADMIN` → `REGION_MANAGER` → `BRANCH_MANAGER` → `STAFF`).
- **Không mặc định 2 chi nhánh cùng miền là được tự động điều chuyển cho nhau** (VD: NẾP Hà Nội ↔ NẾP Hải Phòng ~105 km, NẾP Sài Gòn – Trung tâm ↔ NẾP Cần Thơ ~169 km, NẾP Đà Nẵng ↔ NẾP Huế ~95 km đều **KHÔNG** tự động đề xuất điều chuyển thông thường).
- **Khu vực điều phối (Fulfillment Zone) khởi tạo (`V108__demo_fulfillment_zones.sql`):**
  - `HCM_METRO`: **NẾP Sài Gòn – Trung tâm** & **NẾP Sài Gòn – Thảo Điền** (~6.2 km, ~15 phút → **Có thể điều chuyển**).
  - Các khu vực độc lập: `HN_LOCAL` (Hà Nội), `HP_LOCAL` (Hải Phòng), `DN_LOCAL` (Đà Nẵng), `HUE_LOCAL` (Huế), `CT_LOCAL` (Cần Thơ).
- **Thiếu tọa độ đáng tin cậy (`latitude == null || longitude == null`):** hệ thống **không bao giờ tự kết luận đủ điều kiện** (trả về `INELIGIBLE`).

---

## 2. Cấu trúc Database & Entities mới / cập nhật

- **Migration `V13__fulfillment_zones_and_transfer_policy.sql`:**
  - `store_branches`: thêm `fulfillment_zone VARCHAR(64)` và `transfer_enabled BOOLEAN NOT NULL DEFAULT TRUE`.
  - Bảng mới `transfer_policies`: `max_distance_km` (mặc định `30.00`), `max_transit_minutes` (mặc định `60`), `max_transfer_cost` (mặc định `150000`), `require_same_zone` (`TRUE`), `allow_cross_region_exception` (`TRUE`), `avg_speed_kmh` (`25.00`).
  - `stock_transfers`: thêm `related_order_id` (FK → `orders.id`), `special_approval_required`, `exception_reason`, `estimated_distance_km`, `estimated_transit_minutes`, `estimated_cost`.
- **Demo Seed `V108__demo_fulfillment_zones.sql`:** Gán Fulfillment Zone và tọa độ tham chiếu cho cả 7 chi nhánh.
- **Entities / Repositories / Services:**
  - Mới: `TransferPolicy.java`, `TransferPolicyRepository.java`, `FulfillmentPolicyService.java`.
  - Cập nhật: `StoreBranch.java`, `StockTransfer.java`, `StockTransferAdminController.java`.

---

## 3. Giao diện Admin & Phân quyền

- **`GET /admin/transfers/find-source` (`templates/admin/transfers/find-source.html`):**
  - Chọn Chi nhánh đang thiếu (đích) + Biến thể (Sản phẩm / Màu / Size / SKU) + Số lượng cần.
  - Hiển thị bảng đánh giá từng chi nhánh nguồn theo 3 nhóm rõ ràng:
    1. **Có thể điều chuyển (`ELIGIBLE`)** — kèm nút tạo phiếu chuyển 1 chạm.
    2. **Cần phê duyệt đặc biệt (`SPECIAL_APPROVAL`)** — chỉ `ADMIN` có nút **Duyệt ngoại lệ**; quản lý chi nhánh thấy nhãn *"Cần ADMIN duyệt"*.
    3. **Không đủ điều kiện (`INELIGIBLE`)** — ghi rõ lý do (hết hàng / thiếu tọa độ / tạm ngưng).
- **`GET/POST /admin/transfers/policy` (`templates/admin/transfers/policy.html`):**
  - Chỉ `ADMIN` (`@PreAuthorize("hasRole('ADMIN')")`, chặn `403` với `BRANCH_MANAGER`/`STAFF`) được cấu hình ngưỡng `maxDistanceKm`, `maxTransitMinutes`, `maxTransferCost`, `requireSameZone`, `allowCrossRegionException`, `avgSpeedKmh`.
- **Liên kết từ trang xử lý đơn hàng (`templates/admin/orders/detail.html`):** Nút **"Tìm nguồn hàng điều chuyển"** dẫn thẳng sang `/admin/transfers/find-source?targetBranchId=...&orderId=...`.
- **Bảo toàn nghiệp vụ cũ:** Quy trình phiếu `DRAFT → PENDING → APPROVED → IN_TRANSIT (trừ kho nguồn) → RECEIVED (cộng đúng số lượng thực nhận, ghi discrepancyNote)` với `transitionStatus` nguyên tử và WebSocket thông báo được giữ nguyên 100%.

---

## 4. Kết quả kiểm thử & Phân loại trạng thái

- **Kiểm thử tự động:** `FulfillmentDistanceTransferTest` + `StockTransferServiceTest` (**100% PASS**).

| Kịch bản kiểm thử | Trạng thái | Ghi chú |
|---|---|---|
| 1. Hai chi nhánh gần nhau cùng Zone & đủ hàng (`SG-THAODIEN` → `SG-CENTRAL`, ~6.2 km) | **PASS** | Đánh giá `ELIGIBLE` |
| 2. Hai chi nhánh cùng miền nhưng ở xa (`HP` → `HN` ~105 km, `CT` → `SG-CENTRAL` ~169 km) | **PASS** | Không tự động đề xuất (`SPECIAL_APPROVAL`) |
| 3. Chi nhánh thiếu tọa độ đáng tin cậy (`latitude/longitude = null`) | **PASS** | Trả về `INELIGIBLE`, không giả định gần nhau |
| 4. Chi nhánh không đủ số lượng (`1/2`) | **PASS** | Không cho chuyển đủ toàn đơn (`SPECIAL_APPROVAL`) |
| 5. Chi nhánh vượt thời gian vận chuyển tối đa (`maxTransitMinutes = 5`) | **PASS** | Không đề xuất điều chuyển thông thường (`SPECIAL_APPROVAL`) |
| 6. Admin cập nhật ngưỡng khoảng cách/thời gian & chặn `BRANCH_MANAGER` 403 | **PASS** | `POST /admin/transfers/policy` lưu DB thành công |
| 7. Giao dịch xuất/nhận kho điều chuyển, chống trùng & tồn kho nhất quán | **PASS** | Kiểm chứng qua `StockTransferServiceTest` |
| 8. API bản đồ định tuyến đường bộ thực tế (Google Maps / OSRM / Mapbox) | **BLOCKED** | Chưa có API key định tuyến bên ngoài; đang dùng công thức Haversine × hệ số đường bộ 1.25 và ghi rõ là "ước tính" |
| 9. Trạng thái đơn hàng tự động chuyển sang "Chờ điều chuyển" khi khách đặt online tại chi nhánh hết hàng | **PARTIAL** | Hiện đơn hàng vẫn áp dụng nguyên tắc kiểm đủ tồn tại chi nhánh khi đặt (không tạo đơn thiếu hàng); nhân viên/Admin có thể tìm nguồn hàng điều chuyển trực tiếp từ trang chi tiết đơn hàng (`/admin/orders/{id}` → Tìm nguồn hàng điều chuyển) |
