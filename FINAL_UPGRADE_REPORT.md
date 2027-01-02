# BÁO CÁO NÂNG CẤP TOÀN DIỆN WEBSITE — NẾP (FASHION CHAIN)

Ngày thực hiện: 29/12/2026  
Phạm vi: Nâng cấp toàn diện giao diện editorial, trải nghiệm thương hiệu, Hero Video Campaign, Lookbook & Shop The Look, Product Detail, Campaign Management (Admin + Cloudinary/Local video & image upload), và kiểm thử tích hợp trên source code gốc của dự án **NẾP (Fashion Chain)**.

---

## 1. Tổng quan source code trước khi nâng cấp & Bảng đánh giá Audit

Dự án sử dụng **Java 17+ / Spring Boot 3.3.5 / Thymeleaf / Bootstrap 5.3 / Spring Data JPA / Flyway / Spring Security (Stateless JWT trong Cookie HttpOnly + CSRF) / WebSocket STOMP / Cloudinary + Local Fallback**.

| Nhóm chức năng | Hiện trạng trước nâng cấp | Vấn đề phát hiện | Hướng xử lý đã thực hiện |
|---|---|---|---|
| **Trang chủ** | Bootstrap Carousel khuyến mãi cứng với ảnh flatlay + popup `promoAdModal` | Mang cảm giác template khuyến mãi đại trà; chưa có Hero Video Campaign; thiếu cấu trúc editorial của thương hiệu thời trang; chưa có Lookbook, Why Choose Us, Newsletter | Thiết kế lại toàn bộ 12 section editorial: Hero Video Campaign (MP4 thật có Play/Pause, Mute, Modal xem full), Shop by Category, New Arrivals, Best Sellers, Featured Collection, Lookbook, Seasonal Campaign, Special Offers, Why Choose Us, Store Locator, Newsletter, Footer; bỏ popup gây phiền |
| **Header & Nhận diện** | Nền trắng tinh + nút xanh slate `#1E293B`; menu gồm Tất cả, Phong cách, Loại đồ, Ưu đãi | Chưa thống nhất bảng màu thời trang Ivory/Charcoal/Olive/Sand; thiếu các mục điều hướng thương hiệu (`NEW ARRIVALS`, `WOMEN`, `MEN`, `COLLECTION`, `LOOKBOOK`, `ABOUT US`) và Mega Menu | Đồng bộ toàn bộ Design System (`#F5F3ED`, `#252622`, `#68735D`, `#B9A58A`, `#FFFFFF`, Bricolage Grotesque + Be Vietnam Pro); xây dựng Header sticky + Mega Menu 2 cột + Mobile Offcanvas |
| **Giao diện sản phẩm** | Lưới 4:5 có đổi màu theo swatch, hover ảnh mặt sau, lọc đa tiêu chí, Quick View | Đã hoạt động tốt với dữ liệu thật; chỉ cần đồng bộ token màu sắc | Giữ nguyên toàn bộ nghiệp vụ lọc, swatch, Quick View và áp dụng bảng màu thương hiệu mới |
| **Chi tiết sản phẩm** | Có gallery theo màu, zoom modal, Smart Size Recommender, tồn kho từng chi nhánh, đánh giá xác thực đã mua, Mix & Match, Recently Viewed | Nút "Chọn ngay size gợi ý" trong Smart Size bị lệch selector (`[data-size]` thay vì `input[name="optSize"]`); thiếu mục Hướng dẫn bảo quản & Form dáng rõ ràng; phần Mix & Match chưa gắn với hệ sinh thái Lookbook | Sửa lỗi selector Smart Size Recommender; bổ sung accordion "Mô tả, chất liệu & form dáng", "Hướng dẫn bảo quản", "Giao hàng & đổi trả"; nâng cấp mục **Complete The Outfit** gắn liên kết Lookbook |
| **Lookbook & Shop The Look** | Chưa có | Thiếu hoàn toàn trang Lookbook và tính năng mua nhiều sản phẩm từ một bộ phối đồ | Xây dựng mới hoàn chỉnh: bảng DB `lookbooks`, `lookbook_items` (liên kết `products` thật), trang `/lookbook`, trang `/lookbook/{slug}` có hotspot tương tác, chọn màu/size/chi nhánh xem tồn kho thật, thêm từng món hoặc mua cả bộ qua `POST /api/cart/batch` |
| **Giỏ hàng & Đặt hàng** | Đã hoàn thiện: tách đơn theo chi nhánh, trừ kho nguyên tử (`decreaseStock`), mã giảm giá nguyên tử, VNPay sandbox + COD, đổi trả | Hoạt động ổn định, có `ConcurrentCheckoutTest` kiểm chứng chống bán vượt tồn | Giữ nguyên 100% logic gốc, bổ sung thêm `POST /api/cart/batch` cho Shop The Look dùng lại `CartService` |
| **Tài khoản & Bảo mật JWT** | Stateless JWT trong cookie `HttpOnly` + `RefreshToken` + CSRF cookie + quên mật khẩu OTP | Hoạt động chặt chẽ | Giữ nguyên cơ chế JWT/CSRF; mở quyền công khai cho `/lookbook/**`, `/about`, `/videos/**`, `/api/newsletter/subscribe`; khóa `/admin/campaigns/**` và `/admin/lookbooks/**` chỉ cho `ADMIN` |
| **Quản lý chi nhánh & Kho** | 3 chi nhánh (HN, ĐN, HCM), tồn kho theo biến thể/chi nhánh, nhập/xuất, lịch sử kho, điều chuyển giữa chi nhánh, `BranchScope` | Hoạt động đầy đủ và có test kiểm chứng | Giữ nguyên toàn bộ nghiệp vụ chuỗi cửa hàng và kiểm soát phạm vi chi nhánh |
| **Admin & Campaign Management** | Dashboard có 6 biểu đồ Chart.js, KPI, lọc ngày/năm/chi nhánh, quản lý đầy đủ đơn/kho/SP/user | Chưa có module quản lý Campaign (Hero Video, Banner theo mùa) và Lookbook | Xây dựng module **Campaigns & Lookbook** (`/admin/campaigns`, `/admin/lookbooks`) với CRUD đầy đủ, upload Video/Poster/Banner, gắn sản phẩm thật vào Lookbook, xem trước trực tiếp trước khi xuất bản |
| **WebSocket** | STOMP `/ws` với `StompAccessGuard`, chat realtime & thông báo realtime | Hoạt động ổn định | Giữ nguyên không làm hỏng luồng realtime |
| **Cloudinary** | `ImageService` hỗ trợ upload ảnh JPG/PNG/WebP/GIF (<5MB), kiểm tra magic bytes, `afterCommit` delete, fallback `/uploads` | Chưa hỗ trợ upload **video** (MP4/WebM) cho Campaign | Mở rộng `ImageService` thêm `uploadVideo` (MP4/WebM tối đa 30MB, kiểm tra magic bytes `ftyp`/EBML, `resource_type: video` trên Cloudinary, local fallback `/uploads/campaigns/videos`) và tăng giới hạn multipart lên 35MB |
| **Responsive** | Đã có grid responsive cơ bản | Cần kiểm tra bố cục mới (Hero Video, Mega Menu, Lookbook, Shop The Look) trên desktop/tablet/mobile | Thiết kế media queries riêng cho `<=1199px`, `<=767px`, `<=399px`, đảm bảo không tràn ngang |

---

## 2. Các vấn đề được phát hiện trong quá trình kiểm tra

1. **Lệch định vị thương hiệu trên trang chủ:** Banner dạng slider khuyến mãi đại trà và modal popup quảng cáo làm mất cảm giác tối giản của thương hiệu thời trang thực tế.
2. **Thiếu tài nguyên & cơ sở dữ liệu cho nội dung editorial:** Chưa có bảng lưu Campaign, Lookbook, Lookbook Items và Newsletter Subscribers.
3. **Lỗi nhỏ ở Smart Size Recommender (`shop/detail.html`):** Script tìm `[data-size]` nhưng input size thực tế là `input[name="optSize"]`, khiến nút "Chọn ngay size gợi ý" không tự chọn size.
4. **Giới hạn upload multipart (`6MB`) và `ImageService`:** Chưa đủ cho file video MP4/WebM của Hero Campaign.

---

## 3. Những chức năng đã nâng cấp

- **Design System thống nhất (Ivory `#F5F3ED`, Charcoal `#252622`, Olive `#68735D`, Sand `#B9A58A`, White `#FFFFFF`):** Cập nhật toàn bộ token CSS trong `static/css/app.css`, giữ font `Bricolage Grotesque` + `Be Vietnam Pro` hiển thị chuẩn tiếng Việt.
- **Header & Navigation:** Nâng cấp thanh điều hướng sticky với `Trang chủ`, `NEW ARRIVALS`, `WOMEN`, `MEN`, `COLLECTION` (Mega Menu), `LOOKBOOK`, `ABOUT US`, kết hợp tìm kiếm gợi ý nhanh, bộ chọn chi nhánh, thông báo, wishlist, giỏ hàng và menu mobile offcanvas.
- **Trang chủ 12 section editorial (`index.html`):** Tích hợp **Hero Video Campaign** dùng video MP4 thực tế (`/videos/nep-campaign-2026.mp4` từ nguồn miễn phí bản quyền Mixkit) cùng poster dự phòng, điều khiển phát/tạm dừng, bật/tắt tiếng và Modal `WATCH CAMPAIGN`. Toàn bộ sản phẩm, voucher, chi nhánh, campaign, lookbook đều lấy từ database.
- **Trang chi tiết sản phẩm (`shop/detail.html`):** Bổ sung accordion Form dáng & Hướng dẫn bảo quản, nâng cấp khu vực **Complete The Outfit**, sửa lỗi nút áp dụng Smart Size Recommender.
- **ImageService & Cloudinary:** Bổ sung `uploadVideo` & `deleteVideo` (MP4/WebM tối đa 30MB, kiểm tra magic bytes, xóa an toàn `afterCommit`, fallback cục bộ khi chưa cấu hình Cloudinary).

---

## 4. Những chức năng mới đã triển khai

1. **Lookbook Gallery (`/lookbook`):** Trưng bày các bộ sưu tập editorial (`THE OFFICE EDIT`, `EVERYDAY ESSENTIALS`, `WEEKEND STYLE`, `MINIMAL COLLECTION`) với bố cục xen kẽ ảnh ngang rộng và thẻ dọc 4:5.
2. **Interactive Shop The Look (`/lookbook/{slug}`):**
   - Ảnh phối đồ lớn có **hotspot đánh số** bấm vào để nổi bật từng món đồ.
   - Đổi ảnh phối đồ phụ từ gallery.
   - Chọn chi nhánh để xem tồn kho thời gian thực cho từng biến thể màu/size.
   - Thêm từng món hoặc chọn nhiều món để **mua trọn bộ vào giỏ hàng** qua `POST /api/cart/batch`.
3. **Trang giới thiệu thương hiệu (`/about`):** Trình bày câu chuyện thương hiệu NẾP, triết lý thiết kế và 3 chi nhánh.
4. **Campaign & Lookbook Management trong Admin (`/admin/campaigns`, `/admin/lookbooks`):**
   - Tạo/sửa/bật-tắt/xóa chiến dịch Hero Video, Seasonal, Promo; upload Video/Poster/Banner; thiết lập ngày bắt đầu/kết thúc, thứ tự hiển thị; **xem trước trực tiếp** trước khi xuất bản.
   - Tạo/sửa/bật-tắt/xóa Lookbook, upload ảnh bìa, lọc và gắn sản phẩm thật từ kho.
   - Bảo vệ backend chỉ cho vai trò `ADMIN` (`SecurityConfig`).
5. **Đăng ký Newsletter lưu database (`POST /api/newsletter/subscribe`):** Validate email, chống trùng lặp và phản hồi trạng thái rõ ràng.

---

## 5. Danh sách file đã thêm

- **Database Migrations & Demo Data:**
  - `src/main/resources/db/migration/V9__campaigns_lookbooks_newsletter.sql`
  - `src/main/resources/db/demo/V104__demo_campaigns_lookbooks.sql`
- **Media:**
  - `src/main/resources/static/videos/nep-campaign-2026.mp4` (video thời trang MP4 miễn phí bản quyền từ Mixkit, 2.96 MB)
- **Entities & Enum:**
  - `src/main/java/com/fashionchain/entity/enums/CampaignType.java`
  - `src/main/java/com/fashionchain/entity/Campaign.java`
  - `src/main/java/com/fashionchain/entity/Lookbook.java`
  - `src/main/java/com/fashionchain/entity/LookbookItem.java`
  - `src/main/java/com/fashionchain/entity/NewsletterSubscriber.java`
- **Repositories:**
  - `src/main/java/com/fashionchain/repository/CampaignRepository.java`
  - `src/main/java/com/fashionchain/repository/LookbookRepository.java`
  - `src/main/java/com/fashionchain/repository/LookbookItemRepository.java`
  - `src/main/java/com/fashionchain/repository/NewsletterSubscriberRepository.java`
- **DTOs & Services:**
  - `src/main/java/com/fashionchain/dto/CampaignForm.java`
  - `src/main/java/com/fashionchain/dto/LookbookForm.java`
  - `src/main/java/com/fashionchain/service/CampaignService.java`
  - `src/main/java/com/fashionchain/service/LookbookService.java`
  - `src/main/java/com/fashionchain/service/NewsletterService.java`
- **Controllers:**
  - `src/main/java/com/fashionchain/controller/web/LookbookController.java`
  - `src/main/java/com/fashionchain/controller/web/admin/CampaignAdminController.java`
  - `src/main/java/com/fashionchain/controller/api/NewsletterApiController.java`
  - `src/main/java/com/fashionchain/controller/api/CartApiController.java`
- **Templates:**
  - `src/main/resources/templates/lookbook/index.html`
  - `src/main/resources/templates/lookbook/detail.html`
  - `src/main/resources/templates/shop/about.html`
  - `src/main/resources/templates/admin/campaigns/list.html`
  - `src/main/resources/templates/admin/campaigns/form.html`
  - `src/main/resources/templates/admin/campaigns/lookbook-form.html`
- **Tests:**
  - `src/test/java/com/fashionchain/web/CampaignAndLookbookTest.java`

---

## 6. Danh sách file đã chỉnh sửa

- `src/main/resources/application.yml` (tăng giới hạn multipart lên 35MB/50MB cho upload video)
- `src/main/java/com/fashionchain/config/SecurityConfig.java` (mở route công khai mới & khóa `/admin/campaigns/**`, `/admin/lookbooks/**` cho `ADMIN`)
- `src/main/java/com/fashionchain/service/ImageService.java` (bổ sung `uploadVideo`, `deleteVideo`, `hasValidVideoSignature`)
- `src/main/java/com/fashionchain/controller/web/HomeController.java` (nạp `heroCampaign`, `seasonalCampaign`, `lookbooks`, `onSale` thật từ DB)
- `src/main/resources/static/css/app.css` (cập nhật bảng màu Design System và CSS cho Hero Video, Mega Menu, Lookbook, Shop The Look, Newsletter)
- `src/main/resources/templates/layout/base.html` (nâng cấp Header, Mega Menu, Mobile Offcanvas, Footer)
- `src/main/resources/templates/layout/admin.html` (thêm mục `Campaigns & Lookbook` vào sidebar Admin)
- `src/main/resources/templates/index.html` (thiết kế lại hoàn toàn 12 section editorial với Hero Video Campaign)
- `src/main/resources/templates/shop/detail.html` (bổ sung Form dáng & Bảo quản, nâng cấp Complete The Outfit, sửa lỗi Smart Size)

---

## 7. Các bảng database mới (Flyway `V9__campaigns_lookbooks_newsletter.sql`)

Không chỉnh sửa hoặc làm mất dữ liệu các bảng hiện có; chỉ thêm 4 bảng mới tương thích MySQL 8 và H2:
- `campaigns`: lưu thông tin chiến dịch, loại (`HERO_VIDEO`, `SEASONAL`, `PROMO`), URL & `public_id` cho video/poster/banner, CTA, lịch hiển thị, thứ tự ưu tiên.
- `lookbooks`: lưu bộ sưu tập Lookbook, slug duy nhất, mùa, ảnh bìa, danh sách ảnh phối đồ, lịch hiển thị.
- `lookbook_items`: bảng nối `lookbooks` ↔ `products` (khóa ngoại `ON DELETE CASCADE`, unique `(lookbook_id, product_id)`), kèm `styling_note` và tọa độ hotspot `(hotspot_x, hotspot_y)`.
- `newsletter_subscribers`: lưu danh sách email đăng ký nhận bản tin.

---

## 8. Hướng dẫn cấu hình Cloudinary (Ảnh & Video)

Mở file `application-local.yml` ở thư mục gốc của project (không commit lên Git) và bổ sung:

```yaml
app:
  cloudinary:
    cloud-name: YOUR_CLOUD_NAME
    api-key: YOUR_API_KEY
    api-secret: YOUR_API_SECRET
  upload:
    local-fallback: true
    local-dir: uploads
```

Hoặc đặt qua biến môi trường: `CLOUDINARY_CLOUD_NAME`, `CLOUDINARY_API_KEY`, `CLOUDINARY_API_SECRET`.  
- Khi cấu hình đầy đủ: ảnh tải lên `fashion-chain/...` (`resource_type: image`), video MP4/WebM tải lên `fashion-chain/campaigns/videos` (`resource_type: video`), không bao giờ để lộ `api-secret` ra frontend.
- Khi để trống (môi trường demo/local): hệ thống tự động dùng chế độ **Local Fallback** lưu an toàn vào thư mục `uploads/` và phục vụ tại `/uploads/**`.

---

## 9. Hướng dẫn chạy dự án

**Chạy nhanh (profile `demo`, H2 trong bộ nhớ, tự nạp toàn bộ 64 sản phẩm + Campaigns + Lookbooks):**
```powershell
mvn spring-boot:run "-Dspring-boot.run.profiles=demo"
```
Truy cập:
- Storefront: `http://localhost:8080`
- Lookbook: `http://localhost:8080/lookbook`
- Admin Campaigns & Lookbook: `http://localhost:8080/admin/campaigns` (đăng nhập `admin@fashion.vn` / `123456`)

**Chạy với MySQL 8:** Flyway sẽ tự động áp dụng `V9__campaigns_lookbooks_newsletter.sql` khi khởi động. Để nạp dữ liệu mẫu Campaign & Lookbook vào MySQL, chạy thêm `src/main/resources/db/demo/V104__demo_campaigns_lookbooks.sql`.

---

## 10. Kết quả kiểm thử

### Kiểm thử tự động (`mvn test`)
- **Kết quả:** **191/191 bài test PASS** (`Failures: 0, Errors: 0, Skipped: 0`, `BUILD SUCCESS`).
- Bao gồm toàn bộ 185 bài test cũ (JWT, CSRF, RBAC, `ConcurrentCheckoutTest`, WebSocket, Inventory, Stock Transfer, Product Color Media, Catalog/Order/Storefront pages) + 6 bài test tích hợp mới trong `CampaignAndLookbookTest`.

### Bảng phân loại trạng thái từng hạng mục

| Hạng mục | Trạng thái | Ghi chú kiểm chứng |
|---|---|---|
| Audit toàn bộ source code | **PASS** | Đã đọc đầy đủ backend, templates, CSS, JS, Flyway migrations và test suite |
| Design System (Ivory/Charcoal/Olive/Sand/White) | **PASS** | Áp dụng thống nhất toàn bộ storefront & admin |
| Header + Mega Menu + Sticky + Mobile Offcanvas | **PASS** | Kiểm chứng render & route qua `StorefrontDataTest` & `CampaignAndLookbookTest` |
| Trang chủ 12 section + Hero Video Campaign (MP4 thật) | **PASS** | Video MP4 thực tế 2.96MB, có poster, play/pause, mute, Watch Campaign modal |
| Lookbook & Interactive Shop The Look | **PASS** | Liên kết sản phẩm thật từ DB, hotspot tương tác, tồn kho thật theo chi nhánh, `POST /api/cart/batch` đã test |
| Complete The Outfit & Nâng cấp Chi tiết SP | **PASS** | Bổ sung Form dáng & Bảo quản, sửa lỗi Smart Size Recommender |
| Campaign & Lookbook Management (Admin) | **PASS** | CRUD đầy đủ, Live Preview, RBAC chặn `STAFF`/`BRANCH_MANAGER` 403 |
| Upload Video & Ảnh (Local Fallback + Cloudinary code) | **PASS** | Đã triển khai & test kiểm tra magic bytes MP4/WebM; upload trực tiếp lên cloud thật ở trạng thái **BLOCKED** do máy chưa điền Cloudinary API credentials trong `application-local.yml` (Local Fallback đang hoạt động bình thường) |
| Newsletter Subscription | **PASS** | Lưu vào bảng `newsletter_subscribers`, test hợp lệ & email sai định dạng |
| Nghiệp vụ chuỗi cửa hàng (Kho, Điều chuyển, Tách đơn) | **PASS** | 100% test hiện có PASS không hồi quy |
| Membership / Loyalty Tiers / Restock Notification / Online Reservation | **NOT IMPLEMENTED** | Các hạng mục tùy chọn mở rộng ở Phần 7; chưa triển khai trong đợt này để tập trung ưu tiên chất lượng storefront, Hero Video, Lookbook/Shop The Look và Campaign Management |

---

## 11. Những chức năng chưa hoàn thành & Hướng phát triển tiếp

1. **Kết nối Cloudinary thực tế (`BLOCKED` do thiếu credentials):** Điền `CLOUDINARY_CLOUD_NAME`, `CLOUDINARY_API_KEY`, `CLOUDINARY_API_SECRET` vào `application-local.yml` để đẩy ảnh/video trực tiếp lên CDN.
2. **Các tính năng mở rộng tùy chọn (Phần 7):** Có thể phát triển tiếp ở giai đoạn sau gồm: Tích điểm thành viên & Loyalty Tiers, Đăng ký thông báo khi có hàng trở lại (Restock Notification), Đặt lịch giữ đồ thử tại chi nhánh (Online Store Reservation).
3. **Tùy chỉnh tọa độ Hotspot trực quan trong Admin Lookbook:** Hiện tọa độ hotspot được gán mặc định hợp lý theo thứ tự sản phẩm; có thể nâng cấp thêm giao diện kéo-thả chấm hotspot trực tiếp trên ảnh bìa Lookbook.
