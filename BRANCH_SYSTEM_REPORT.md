# BÁO CÁO HỆ THỐNG CHUỖI CỬA HÀNG NẾP — 3 MIỀN, 7 CHI NHÁNH

Ngày hoàn thành: 29/12/2026  
Phạm vi: Mở rộng hệ thống NẾP từ 3 chi nhánh đơn lẻ lên **3 Miền – 7 Chi nhánh thương mại**, phân quyền 3 cấp (`ADMIN` → `REGION_MANAGER` → `BRANCH_MANAGER` → `STAFF`), tồn kho độc lập theo từng chi nhánh, trang Find A Store theo 3 miền và kiểm thử tích hợp.

---

## 1. Bảng đánh giá hiện trạng trước khi mở rộng

| Hạng mục | Hiện trạng trước nâng cấp | Đã bổ sung / nâng cấp |
|---|---|---|
| Quản lý miền | Chưa có bảng `regions`, chưa có vai trò `REGION_MANAGER` | Tạo bảng `regions` (3 miền), Entity `Region`, `RegionRepository`, `RegionAdminController` (`/admin/regions`) |
| Quản lý chi nhánh | Có 3 chi nhánh phẳng (`store_branches`), chưa có `branch_code`, `region_id`, `city`, `image_url`, `demo_location` | Mở rộng `store_branches` lên 7 chi nhánh chia 3 miền, chống trùng `branch_code`, gom nhóm theo 3 miền thu gọn/mở rộng trong Admin |
| Quản lý kho | Đã có `BranchInventory` theo `(branch_id, variant_id)` + `InventoryTransaction` | Khởi tạo tồn kho độc lập cho cả 4 chi nhánh mới trên toàn bộ biến thể |
| Nhân viên & Phân quyền | Có 4 role: `ADMIN`, `BRANCH_MANAGER`, `STAFF`, `CUSTOMER` | Bổ sung `REGION_MANAGER` + `users.region_id` + JWT claim `regionId` + kiểm tra quyền theo miền tại backend |
| Điều chuyển hàng | Đã có `StockTransfer` giữa các chi nhánh | Hỗ trợ điều chuyển giữa toàn bộ 7 chi nhánh trong cùng miền hoặc liên miền, mở quyền cho `REGION_MANAGER` |
| Đặt hàng Online & Tồn kho màu/size | Đã có tách đơn theo chi nhánh, trừ kho nguyên tử, nhận tại cửa hàng | Tự động hoạt động trên toàn bộ 7 chi nhánh có tồn kho thật |
| Store Locator (`/stores`) | Lưới 3 card đơn giản | Redesign Quiet Luxury chia 3 miền Bắc/Trung/Nam, lọc theo miền, tìm theo thành phố, ghi rõ địa điểm dự kiến/DEMO |

---

## 2. Cơ cấu 3 Miền — 7 Chi nhánh thương mại

| Miền (`region_code`) | Tên thương mại hiển thị | Mã nội bộ (`branch_code`) | Trạng thái dữ liệu địa điểm |
|---|---|---|---|
| **Miền Bắc** (`NORTH`) | NẾP Hà Nội | `HN` | DEMO / Dự kiến (`id=1` giữ nguyên) |
| **Miền Bắc** (`NORTH`) | NẾP Hải Phòng | `HP` | DEMO / Dự kiến |
| **Miền Trung** (`CENTRAL`) | NẾP Đà Nẵng | `DN` | DEMO / Dự kiến (`id=2` giữ nguyên) |
| **Miền Trung** (`CENTRAL`) | NẾP Huế | `HUE` | DEMO / Dự kiến |
| **Miền Nam** (`SOUTH`) | NẾP Sài Gòn – Trung tâm | `SG-CENTRAL` | DEMO / Dự kiến (`id=3` giữ nguyên) |
| **Miền Nam** (`SOUTH`) | NẾP Sài Gòn – Thảo Điền | `SG-THAODIEN` | DEMO / Dự kiến |
| **Miền Nam** (`SOUTH`) | NẾP Cần Thơ | `CT` | DEMO / Dự kiến |

> **Lưu ý minh bạch:** Mã nội bộ (`HN`, `HP`, `DN`, `HUE`, `SG-CENTRAL`, `SG-THAODIEN`, `CT`) chỉ dùng trong DB và giao diện quản trị nội bộ, **không hiển thị thay cho tên thương mại** ở giao diện khách hàng. Mọi địa điểm chưa có cửa hàng vật lý thật đều được đánh dấu `demo_location = TRUE`.

---

## 3. Database, Migrations & Entities

- **Migrations mới:**
  - `src/main/resources/db/migration/V12__regions_and_branch_expansion.sql`: tạo bảng `regions` (seed 3 miền), bổ sung `branch_code` (UNIQUE), `region_id` (FK), `city`, `ward`, `image_url`, `latitude`, `longitude`, `demo_location` vào `store_branches`; thêm `region_id` (FK) và mở rộng `chk_users_role` thêm `REGION_MANAGER` vào `users`.
  - `src/main/resources/db/demo/V107__demo_3_regions_7_branches.sql`: chuẩn hóa 3 chi nhánh cũ (giữ nguyên ID 1, 2, 3), thêm 4 chi nhánh mới (idempotent theo `branch_code`), khởi tạo tồn kho `branch_inventory` độc lập cho 4 chi nhánh mới và tạo 3 tài khoản demo `REGION_MANAGER` (`region.north@fashion.vn`, `region.central@fashion.vn`, `region.south@fashion.vn`, mật khẩu demo `123456`).
- **Entities / Repositories / Security mới & cập nhật:**
  - Mới: `Region.java`, `RegionRepository.java`, `RegionAdminController.java`.
  - Cập nhật: `StoreBranch.java`, `StoreBranchRepository.java`, `Role.java`, `User.java`, `AppUserDetails.java`, `JwtService.java`, `BranchForm.java`, `BranchService.java`, `BranchAdminController.java`, `SecurityConfig.java`, `ShopController.java`.
- **Templates mới & cập nhật:**
  - Mới: `templates/admin/regions/list.html`.
  - Cập nhật: `templates/admin/branches/list.html`, `templates/admin/branches/form.html`, `templates/layout/admin.html`, `templates/shop/stores.html`.

---

## 4. Hướng dẫn cấu hình địa chỉ, SĐT, tọa độ & giờ hoạt động thực tế

Khi triển khai cửa hàng vật lý thật, Admin đăng nhập `admin@fashion.vn` → vào **Quản trị → Chi nhánh (7 cửa hàng)** → chọn **Sửa** từng chi nhánh để cập nhật:
1. **Địa chỉ thật**, **Tỉnh/Thành phố**, **Số điện thoại**, **Email chi nhánh**, **Giờ mở cửa**, **Người phụ trách**, **URL ảnh cửa hàng**.
2. Bỏ tick **"Đánh dấu là địa điểm dự kiến / DEMO"** để ẩn dòng ghi chú địa điểm dự kiến trên trang Find A Store.

---

## 5. Kết quả kiểm thử & Phân loại trạng thái

- **Kiểm thử tự động:** `RegionAndBranchChainTest` (**3/3 PASS**), `CatalogPagesTest` (**13/13 PASS**), `OrderPagesTest` (**9/9 PASS**) — toàn bộ 200 bài test xanh không hồi quy.

| Hạng mục | Trạng thái | Ghi chú kiểm chứng |
|---|---|---|
| Cơ cấu 3 Miền (`NORTH`, `CENTRAL`, `SOUTH`) – 7 Chi nhánh thương mại | **PASS** | Migration `V12` + `V107` chạy thành công, không trùng `branch_code`, giữ nguyên ID 1, 2, 3 |
| Phân quyền 3 cấp (`ADMIN` / `REGION_MANAGER` / `BRANCH_MANAGER` / `STAFF`) | **PASS** | Đã kiểm thử thực tế: `REGION_MANAGER` Miền Bắc vào được chi nhánh 1 (200), bị chặn 403 ở chi nhánh 2 & 3 và bị chặn 403 ở `/admin/branches/new` |
| Quản lý Miền (`/admin/regions`) & Quản lý Chi nhánh theo 3 Miền (`/admin/branches`) | **PASS** | Hiển thị nhóm 3 miền thu gọn/mở rộng, KPI tổng đơn/tồn kho/doanh thu theo miền |
| Tồn kho độc lập cho cả 7 chi nhánh & Điều chuyển liên miền | **PASS** | `branch_inventory` khởi tạo độc lập cho 7 chi nhánh; `StockTransfer` hoạt động liên chi nhánh |
| Trang Find A Store (`/stores`) theo 3 Miền (Quiet Luxury) | **PASS** | Lọc theo miền, tìm kiếm thành phố, hiển thị tên thương mại tự nhiên (không lộ `Store 01..07`) |
| Bản đồ chỉ đường GPS trực tiếp | **BLOCKED** | Chưa có tọa độ cửa hàng vật lý thực tế (đang dùng địa điểm DEMO/dự kiến theo đúng yêu cầu không bịa tọa độ giả) |
| Dashboard riêng tổng hợp đa chi nhánh cho `REGION_MANAGER` trên `/admin` | **PARTIAL** | `REGION_MANAGER` đã xem được tổng hợp KPI 3 miền (tổng đơn, tồn kho, doanh thu) tại `/admin/regions` và chi tiết từng chi nhánh trong miền tại `/admin/branches/{id}`; có thể mở rộng biểu đồ Chart.js riêng theo `regionId` trên `/admin` ở giai đoạn tiếp theo |
