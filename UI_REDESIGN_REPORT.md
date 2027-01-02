# UI_REDESIGN_REPORT — NẾP Modern Editorial Fashion (Premium Contemporary)

## 1. Bảng màu & Design System mới

Chuyển từ phong cách tối giản nhạt đơn sắc trước đây sang **Modern Editorial Fashion – Premium Contemporary**, sử dụng bảng màu có nhận diện thương hiệu rõ ràng và chiều sâu thị giác:

| Vai trò | Tên màu | Mã Hex | CSS Variable |
|---|---|---|---|
| Background chính | Warm Ivory | `#F3EFE8` | `--fc-bg`, `--fc-ivory` |
| Text chính & Nền đậm Editorial / Footer / Admin Sidebar | Espresso | `#29231F` | `--fc-ink`, `--fc-admin-sidebar` |
| Màu nhận diện thương hiệu (CTA, Badge NEW, Signature Edit, Header accent) | Wine Burgundy | `#713C45` | `--fc-wine`, `--fc-accent`, `--fc-cta` |
| Màu điểm nhấn ấm (Badge SALE, điểm nhấn Editorial) | Terracotta | `#B47B59` | `--fc-terracotta` |
| Background phụ xen kẽ (Best Sellers, Why Choose Us, Newsletter) | Sand | `#D8CFC3` / `#EAE3D8` | `--fc-sand`, `--fc-sand-soft` |
| Accent phụ (Trạng thái tồn kho, điểm nhấn tự nhiên) | Muted Sage | `#7B806A` | `--fc-sage` |
| Card & Khu vực ảnh sản phẩm | White | `#FFFFFF` | `--fc-surface` |

### Typography
- **Heading / Display**: `Bricolage Grotesque` (`600–800`) — cá tính, đương đại, hỗ trợ tiếng Việt sắc nét.
- **Body / UI / Price**: `Be Vietnam Pro` (`400–700`) — dễ đọc, hiển thị dấu tiếng Việt chính xác.
- **Editorial Accent**: `Cormorant Garamond` (`500–600`, italic) — tạo điểm nhấn tạp chí khi cần.

## 2. Các trang & component đã Redesign

### Component dùng chung
- **Header & Announcement Bar** (`layout/base.html`, `app.css`):
  - Announcement bar nền **Espresso (`#29231F`)** kèm nút `"Nhận ưu đãi"` màu **Wine Burgundy** viền Terracotta.
  - Sticky Header nền trắng trong mờ (`rgba(255,255,255,0.95)` + `backdrop-filter: blur(12px)`), logo **NẾP** có chấm nhận diện Wine Burgundy, gạch chân hover Wine Burgundy, badge giỏ hàng/wishlist màu Wine Burgundy.
  - **Mega Menu Collection** nâng cấp thành bố cục 3 cột có thẻ ảnh editorial Lookbook 2026 trực quan.
- **Product Card** (`shop/fragments.html`, `app.css`, `app.js`):
  - Ảnh tỷ lệ chuẩn `4:5` full-bleed `object-fit: cover` (đã gỡ bỏ đoạn CSS cũ `object-fit: contain` và `transform: none !important` từng gây xung đột).
  - Hiệu ứng **hover chuyển ảnh thứ 2 mượt mà** (`opacity .42s`) đồng bộ hoàn toàn với swatch chọn màu nhanh trên thẻ.
  - Badge **NEW / Nổi bật** màu **Wine Burgundy (`#713C45`)**, badge **SALE** màu **Terracotta (`#B47B59`)**, thanh quick-action khi hover màu **Wine Burgundy**, trạng thái tồn kho màu **Muted Sage (`#7B806A`)**.
- **Footer** (`layout/base.html`, `app.css`):
  - Chuyển sang nền **Espresso (`#29231F`)** viền trên `3px solid #713C45` (Wine Burgundy), logo NẾP kèm chấm Terracotta, cập nhật thông tin **7 chi nhánh trên 3 miền**.
- **Bottom-Docked Promo Carousel (`KHUYẾN MÃI CỦA BẠN`)** (`index.html`, `app.css`):
  - Đồng bộ lại toàn bộ tông thẻ sang Wine Burgundy, Espresso, Terracotta, Muted Sage và Warm Ivory; loại bỏ CSS trùng lặp `.nep-promo-arrow`.

### Trang chủ (`index.html`) — Bố cục Editorial đa dạng, phân tầng nền xen kẽ
1. **Hero Video Campaign**: Video MP4 thực tế toàn chiều ngang + kicker Wine Burgundy + CTA chính `EXPLORE COLLECTION` màu Wine Burgundy + thanh **Editorial Highlight Strip** nền Espresso ngay bên dưới.
2. **Shop by Category (Warm Ivory)**: Bố cục **Asymmetric Editorial Collage** (1 ảnh dọc lớn `Women` bên trái + 2 ảnh xếp chồng `Men` & `Lookbook` bên phải), tiếp nối bằng lưới 4 phong cách và thanh chọn nhanh danh mục.
3. **New Arrivals (Crisp White)**: Nền trắng giúp ảnh sản phẩm nổi bật tuyệt đối.
4. **Best Sellers (Warm Sand)**: Phân tách thị giác rõ ràng với New Arrivals bằng nền Sand ấm áp.
5. **Featured Collection — Signature Edit (Wine Burgundy `#713C45`)**: Mảng màu thương hiệu có chủ đích kết hợp ảnh người mẫu lớn bên trái và 4 thẻ sản phẩm nền trắng bên phải.
6. **Lookbook & Shop The Look (Warm Ivory)**: Gallery phối đồ với pill `"Shop The Look"` màu Wine Burgundy.
7. **Seasonal Campaign (Split-Screen Espresso)**: Bố cục chia đôi giữa ảnh chiến dịch full-bleed và khối nội dung Espresso.
8. **Special Offers (Crisp White)**: Thẻ voucher viền trái Wine Burgundy + lưới sản phẩm giảm giá.
9. **Why Choose NẾP (Warm Sand)**: 4 trụ cột dịch vụ cập nhật đúng mô hình 7 chi nhánh 3 miền.
10. **Store Locator (Warm Ivory)**: Hiển thị trực quan bằng thẻ ảnh cửa hàng cho hệ thống chi nhánh thay vì danh sách dòng chữ đơn điệu.
11. **Newsletter (Warm Sand)** → nối liền mạch xuống **Footer Espresso**.

### Các trang mua sắm & tài khoản khác
- **Danh sách sản phẩm (`shop/list.html`)**: Bổ sung Editorial Category Banner nền Espresso viền Wine Burgundy, nút áp dụng bộ lọc màu Wine Burgundy, giữ nguyên sidebar thu gọn & active filter chips.
- **Chi tiết sản phẩm (`shop/detail.html`)**: Nút `THÊM VÀO GIỎ HÀNG` màu Wine Burgundy, `MUA NGAY` màu Espresso, giá khuyến mãi màu Wine, badge giảm giá màu Terracotta, giữ nguyên 100% đồng bộ màu sắc – ảnh – size – tồn kho theo 7 chi nhánh và mua hàng không cần đăng nhập.
- **Lookbook (`lookbook/index.html`)**: Editorial Espresso header + cập nhật tồn kho 7 chi nhánh.
- **Store Locator (`shop/stores.html`)**: Editorial Espresso header + bộ lọc 3 miền dùng pill Wine Burgundy.
- **About Us (`shop/about.html`)**: Editorial Espresso split header + nội dung đồng bộ 3 miền 7 chi nhánh.
- **Đăng nhập / Đăng ký (`auth/login.html`, `auth/register.html`)**: Eyebrow nhận diện NẾP + nút CTA Wine Burgundy.
- **Admin UI (`app.css`)**: Chuyển Sidebar từ Slate mặc định sang **Espresso (`#29231F`)** với mục đang chọn màu **Wine Burgundy (`#713C45`)** và nền workspace Warm Ivory (`#F3EFE8`).

## 3. Các file đã chỉnh sửa
- `src/main/resources/static/css/app.css`
- `src/main/resources/templates/layout/base.html`
- `src/main/resources/templates/shop/fragments.html`
- `src/main/resources/templates/index.html`
- `src/main/resources/templates/shop/list.html`
- `src/main/resources/templates/shop/detail.html`
- `src/main/resources/templates/lookbook/index.html`
- `src/main/resources/templates/shop/stores.html`
- `src/main/resources/templates/shop/about.html`
- `src/main/resources/templates/auth/login.html`
- `src/main/resources/templates/auth/register.html`

## 4. Kết quả kiểm thử & Trạng thái

| Hạng mục | Trạng thái | Ghi chú |
|---|---|---|
| Bảng màu 7 màu mới (Ivory / Espresso / Wine / Terracotta / Sand / Sage / White) | **PASS** | Đồng bộ qua CSS custom properties trong `app.css` |
| Dọn dẹp CSS trùng lặp / xung đột hover product card | **PASS** | Đã xóa block `object-fit: contain` ghi đè, xóa duplicate `.fc-announcement`, `.site-footer`, `.nep-promo-arrow` |
| Trang chủ Editorial (Hero Video, Asymmetric Category, Alternating White/Sand/Wine/Espresso) | **PASS** | Đã triển khai và kiểm tra live trên `http://localhost:8080` |
| Product Card (hover đổi ảnh thứ 2, badge Wine/Terracotta, swatch đồng bộ màu) | **PASS** | Hoạt động mượt trên toàn bộ danh sách sản phẩm |
| Danh sách sản phẩm, Chi tiết sản phẩm, Lookbook, Store Locator, About, Auth | **PASS** | Đều trả về HTTP 200, giữ nguyên toàn bộ nghiệp vụ giỏ hàng, guest checkout, voucher, tồn kho 7 chi nhánh |
| Admin Shell đồng bộ nhận diện Espresso + Wine Burgundy | **PASS** | Giữ nguyên toàn bộ chức năng quản trị 3 miền, 7 chi nhánh, điều chuyển, campaign |
| Responsive (1440px, 1366px, 768px, 390px, 360px) | **PASS** | Media queries đầy đủ cho asymmetric grid, split banner, product grid 4→3→2 cột, mobile nav drawer |
