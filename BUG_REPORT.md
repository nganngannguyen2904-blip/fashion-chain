# BUG_REPORT — DANH SÁCH LỖI PHÁT HIỆN & XỬ LÝ

## BUG-001 — `BranchService.get(Long id)` ném `BusinessException` khi repository chỉ mock `findById`
- **Chức năng**: Quản lý chi nhánh (`BranchService`)
- **Mức độ nghiêm trọng**: **HIGH**
- **Các bước tái hiện**:
  1. Chạy `mvn clean test` (lần chạy đầu).
  2. Test `BranchServiceTest.deactivate_noOpenOrders_ok` gọi `service.setActive(2L, false)` với `StoreBranchRepository.findById(2L)` được stub.
- **Kết quả mong muốn**: Chi nhánh được tìm thấy và cập nhật `active = false`.
- **Kết quả thực tế**: Ném `BusinessException: Không tìm thấy chi nhánh` tại `BranchService.java:114`.
- **Nguyên nhân**: Khi nâng cấp 3 miền, `BranchService.get(id)` đổi sang gọi `branchRepository.findWithRegionById(id)` mà không fallback sang `findById(id)`.
- **File liên quan**: `src/main/java/com/fashionchain/service/BranchService.java`
- **Trạng thái**: **FIXED & VERIFIED** (`findWithRegionById(id).or(() -> branchRepository.findById(id))` → `BranchServiceTest` PASS 3/3).

---

## BUG-002 — Link vào trang quản trị thiếu nhãn gốc & thiếu role `REGION_MANAGER` trên Header/Detail
- **Chức năng**: Header Navigation & Phân quyền hiển thị (`REGION_MANAGER`)
- **Mức độ nghiêm trọng**: **MEDIUM**
- **Các bước tái hiện**:
  1. Chạy `UiPagesTest.home_showsCategoriesNewestProductsAndBranches` (đăng nhập `staff.hn@fashion.vn` truy cập `/`).
  2. Hoặc đăng nhập tài khoản `REGION_MANAGER` và kiểm tra thanh header / trang chi tiết sản phẩm.
- **Kết quả mong muốn**: Hiển thị liên kết `"Vào trang quản trị"` cho cả 4 role quản trị (`ADMIN`, `REGION_MANAGER`, `BRANCH_MANAGER`, `STAFF`) và ẩn nút mua hàng khách lẻ đối với `REGION_MANAGER`.
- **Kết quả thực tế**: Header chỉ ghi `"Quản trị"` (làm fail `UiPagesTest`) và biểu thức `sec:authorize` bỏ sót role `REGION_MANAGER`.
- **Nguyên nhân**: Quá trình redesign header rút gọn nhãn nút và chưa cập nhật role `REGION_MANAGER` mới thêm vào các fragment cũ.
- **File liên quan**: `src/main/resources/templates/layout/base.html`, `src/main/resources/templates/shop/detail.html`
- **Trạng thái**: **FIXED & VERIFIED** (`UiPagesTest` PASS 3/3).

---

## BUG-003 — `GET /admin/campaigns` lỗi `LazyInitializationException` gây đứt kết nối (`ERR_INCOMPLETE_CHUNKED_ENCODING`)
- **Chức năng**: Quản lý Campaigns & Lookbook (`/admin/campaigns`)
- **Mức độ nghiêm trọng**: **HIGH**
- **Các bước tái hiện**:
  1. Đăng nhập tài khoản `admin@fashion.vn` / `123456`.
  2. Truy cập `http://localhost:8080/admin/campaigns` trên trình duyệt thực tế.
- **Kết quả mong muốn**: Trang quản lý Campaigns & Lookbook hiển thị đầy đủ bảng chiến dịch và bảng Lookbook (HTTP 200).
- **Kết quả thực tế**: Trình duyệt báo `net::ERR_INCOMPLETE_CHUNKED_ENCODING` sau khi flush phần `<head>`; server log ghi `org.hibernate.LazyInitializationException: failed to lazily initialize a collection of role: com.fashionchain.entity.Lookbook.items` tại `admin/campaigns/list.html:141` (`#lists.size(l.items)`).
- **Nguyên nhân**: Ứng dụng cấu hình `spring.jpa.open-in-view: false`, trong khi `LookbookRepository.findAllByOrderByDisplayOrderAscIdDesc()` thiếu `@EntityGraph(attributePaths = {"items"})`. Lỗi bị che khuất trong unit/integration test vì test chạy trong `@Transactional`.
- **File liên quan**: `src/main/java/com/fashionchain/repository/LookbookRepository.java`
- **Trạng thái**: **FIXED & VERIFIED** (đã thêm `@EntityGraph(attributePaths = {"items"})` trên `findAllByOrderByDisplayOrderAscIdDesc()`).

---

## BUG-004 — Icon kính lúp mất tương phản trên `/stores` & text cũ `"3 chi nhánh"` ở thẻ promo
- **Chức năng**: Store Locator (`/stores`) & Promo Dock trên Trang chủ (`/`)
- **Mức độ nghiêm trọng**: **LOW**
- **Các bước tái hiện**:
  1. Mở `/stores` kiểm tra ô tìm kiếm `"Tìm theo thành phố..."` trong banner nền Espresso.
  2. Kiểm tra thẻ promo `FASHION50K` trong thanh `"Khuyến mãi của bạn"` trên trang chủ.
- **Kết quả mong muốn**: Icon kính lúp màu tối rõ ràng trên nền input trắng; text ghi đúng `"7 chi nhánh"`.
- **Kết quả thực tế**: Rule `.nep-page-banner .text-muted` làm icon kính lúp đổi sang màu trắng nhạt trên nền trắng; thẻ promo ghi `"3 chi nhánh"`.
- **File liên quan**: `src/main/resources/templates/shop/stores.html`, `src/main/resources/templates/index.html`
- **Trạng thái**: **FIXED & VERIFIED**.

---

## BUG-005 — Ghi nhận nhỏ về UI Admin (biểu đồ trạng thái & dữ liệu demo hero subtitle)
- **Chức năng**: Admin Dashboard (`/admin`) & Demo seed Campaign
- **Mức độ nghiêm trọng**: **LOW**
- **Mô tả**:
  1. Legend biểu đồ `Tỷ lệ đơn theo trạng thái` trên `/admin` hiển thị 2 nhãn giống nhau `"Đang giao"` (do 2 enum trạng thái cùng map nhãn tương tự).
  2. Dữ liệu seed `campaigns.description` trong file demo migration vẫn chứa cụm `"3 chi nhánh NẾP"` thay vì `"7 chi nhánh NẾP"`.
- **Trạng thái**: **OPEN (Non-blocking LOW)** — không ảnh hưởng nghiệp vụ, ghi nhận cho đợt tinh chỉnh copy/chart tiếp theo.
