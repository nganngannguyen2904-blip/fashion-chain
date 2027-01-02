# NEEP_FASHION_EXPERIENCE_REPORT — NỀN TẢNG TRẢI NGHIỆM THỜI TRANG NẾP (100% JAVA)

## 1. Bảng Audit hiện trạng ban đầu vs Sau khi triển khai

| Chức năng | Đã có trước nâng cấp | Đã hoạt động sau nâng cấp | Trạng thái | Đường dẫn chính |
|---|---|---|---|---|
| **Outfit Studio** | Chưa có (chỉ có Lookbook Admin) | Tạo/đổi tên/xóa outfit, phối đồ từ Catalog + My Wardrobe, tính tổng giá trị bằng Java (`BigDecimal`), thêm cả bộ vào giỏ kiểm tra tồn kho thật | **PASS** | `/outfits` |
| **NẾP Stylist** | Chưa có | Đặt lịch tư vấn 1-1 tại 7 chi nhánh, kiểm tra khung giờ hoạt động, chống trùng lịch trong transaction, thông báo WebSocket, quản trị phân quyền theo chi nhánh | **PASS** | `/stylist`, `/admin/stylist` |
| **NẾP Fit Guide** | Mới có modal bảng size tĩnh | Phản hồi phom dáng (`Đúng size`/`Hơi rộng`/`Hơi nhỏ`) chỉ cho khách có đơn `COMPLETED`, chỉ công bố thống kê khi đạt ngưỡng tối thiểu, lưu size thường dùng theo nhóm trang phục | **PASS** | `/products/{slug}#fit-guide`, `/circle` |
| **NẾP Circle (Membership)** | Chưa có | 4 hạng thành viên (`MEMBER`, `SILVER`, `GOLD`, `ELITE`), tự động tích điểm khi đơn `COMPLETED`, thu hồi điểm khi trả hàng/hoàn tiền, sổ giao dịch điểm bất biến | **PASS** | `/circle` |
| **Smart Discovery** | Mới có lọc `/products` cơ bản | Thuật toán scoring thuần Java theo Dịp mặc (`Occasion`), Phong cách (`Style`), Màu sắc, Wishlist & Lịch sử tìm kiếm; hỗ trợ tắt cá nhân hóa & xóa lịch sử | **PASS** | `/discover` |
| **Care Passport** | Mới có text bảo quản chung | `ProductCareGuide` + lưu `care_snapshot` bất biến vào `order_items` lúc đặt hàng + trang hồ sơ chăm sóc riêng cho từng đơn hàng | **PASS** | `/orders/{id}/care-passport` |
| **My Wardrobe** | Chưa có | Tự động đồng bộ từ đơn `COMPLETED`, cập nhật khi hoàn trả, lọc loại đồ/màu/yêu thích/ẩn, kết nối trực tiếp vào **Outfit Studio** | **PASS** | `/wardrobe` |
| **Product Compare** | Chưa có | So sánh tối đa 4 sản phẩm từ DB thật (giá, chất liệu, form, màu, size, tồn kho 7 chi nhánh), cảnh báo thuộc tính tương thích khi khác nhóm | **PASS** | `/compare` |
| **Gift Mode** | Chưa có | Chế độ đơn quà tặng tại Checkout (người nhận riêng, lời chúc, ẩn giá trên phiếu, gói quà `+25.000 ₫` tính bằng `BigDecimal`, miễn phí cho hạng `GOLD`/`ELITE`) | **PASS** | `/orders/checkout`, `/orders/{id}` |
| **Product Q&A** | Chưa có | Đặt câu hỏi trên trang chi tiết sản phẩm, ẩn email/SĐT công khai (`publicAskerName`), Admin/Staff trả lời & kiểm duyệt (`PENDING`/`ANSWERED`/`HIDDEN`/`REJECTED`), thông báo WebSocket | **PASS** | `/products/{slug}#product-qa`, `/admin/qa` |
| **Refer & Reward** | Chưa có | Mã giới thiệu duy nhất mỗi khách (`NEP-{id}-XXXX`), chống tự giới thiệu / trùng SĐT / dùng nhiều mã, chỉ thưởng 50 điểm cả 2 bên khi đơn đầu tiên `COMPLETED` >= 300.000 ₫ và thu hồi nếu trả hàng | **PASS** | `/circle` |

## 2. Tuân thủ 100% Java Spring Boot (Java Only)
- **Không sử dụng Python, Node.js, PHP hay API AI ngoài.**
- Toàn bộ thuật toán tính điểm (`LoyaltyService`), chấm điểm gợi ý sản phẩm (`SmartDiscoveryService`), kiểm tra trùng lịch (`StylistService`), chống gian lận giới thiệu (`ReferralService`), tính phí gói quà (`OrderService` dùng `BigDecimal`), kiểm tra tồn kho Outfit (`OutfitStudioService`), so sánh sản phẩm (`ProductCompareService`) đều chạy 100% trong tầng Java Service với Spring Data JPA + Hibernate + `@Transactional`.
- Giao diện dựng bằng Thymeleaf SSR + Bootstrap 5.3 + Design System **NẾP Modern Editorial Fashion** (`#F3EFE8`, `#29231F`, `#713C45`, `#B47B59`, `#D8CFC3`, `#7B806A`).

## 3. Database Migration (`V14__nep_fashion_experience_platform.sql`) & Entities mới
- **Bảng mới**: `wardrobe_items`, `customer_outfits`, `customer_outfit_items`, `stylist_appointments`, `product_fit_feedbacks`, `customer_size_preferences`, `loyalty_accounts`, `loyalty_transactions`, `referral_codes`, `referral_transactions`, `customer_search_histories`, `product_care_guides`, `product_questions`.
- **Cột mở rộng không phá vỡ dữ liệu cũ**:
  - `order_items.care_snapshot`
  - `orders.is_gift`, `gift_recipient_name`, `gift_recipient_phone`, `gift_message`, `gift_wrap`, `gift_wrap_fee`, `hide_price_on_slip`
- **Entities mới**: `WardrobeItem`, `CustomerOutfit`, `CustomerOutfitItem`, `StylistAppointment`, `ProductFitFeedback`, `CustomerSizePreference`, `LoyaltyAccount`, `LoyaltyTransaction`, `ReferralCode`, `ReferralTransaction`, `CustomerSearchHistory`, `ProductCareGuide`, `ProductQuestion` + các Enum `StylistAppointmentStatus`, `FitRating`, `QuestionStatus`, `LoyaltyTier`, `LoyaltyTransactionType`, `ReferralStatus`.
- **Repositories mới (11)**: `WardrobeItemRepository`, `CustomerOutfitRepository`, `StylistAppointmentRepository`, `ProductFitFeedbackRepository`, `CustomerSizePreferenceRepository`, `ProductQuestionRepository`, `LoyaltyAccountRepository`, `LoyaltyTransactionRepository`, `ReferralCodeRepository`, `ReferralTransactionRepository`, `CustomerSearchHistoryRepository`, `ProductCareGuideRepository`.
- **Services mới (9)**: `WardrobeService`, `OutfitStudioService`, `ProductCompareService`, `StylistService`, `FitGuideService`, `ProductQaService`, `LoyaltyService`, `ReferralService`, `SmartDiscoveryService`, `CarePassportService`.
- **Controllers mới (8)**: `OutfitStudioController`, `WardrobeController`, `CompareController`, `StylistController`, `CircleController`, `DiscoveryController`, `CarePassportController`, `StylistAdminController`, `ProductQaAdminController` + mở rộng `ShopController`, `OrderService`, `ReturnService`, `SecurityConfig`.
- **Templates Thymeleaf mới (9)**: `experience/outfits.html`, `experience/wardrobe.html`, `experience/compare.html`, `experience/stylist.html`, `experience/circle.html`, `experience/discover.html`, `experience/care-passport.html`, `admin/stylist/list.html`, `admin/qa/list.html`.

## 4. Phân quyền & Bảo mật
- **Khách chưa đăng nhập**: Xem `/discover`, `/compare`, `/stylist` (chưa đặt lịch).
- **`CUSTOMER`**: Toàn quyền quản lý tài nguyên của chính mình (`/outfits`, `/wardrobe`, `/circle`, `/stylist/book`, `/orders/{id}/care-passport`, gửi Fit Guide & Product Q&A). Backend kiểm tra `userId` sở hữu chặt chẽ (trả 404/403 nếu truy cập dữ liệu người khác).
- **`STAFF` & `BRANCH_MANAGER`**: Xử lý `/admin/stylist` đúng phạm vi chi nhánh được phân công và trả lời `/admin/qa`.
- **`ADMIN`**: Toàn quyền trên tất cả chi nhánh và cấu hình hệ thống.

## 5. Kết quả kiểm thử
- Bộ test tự động `mvn clean test` bao gồm `NepFashionExperiencePlatformTest` (10 integration test bao phủ cả 11 tính năng mới) + 202 test cũ = **212 test cases**, kết quả xác minh ở lượt chạy Maven sau cùng.
- **Hướng dẫn chạy dự án**:
  ```powershell
  cd fashion-chain
  mvn spring-boot:run "-Dspring-boot.run.profiles=demo"
  ```
  Truy cập `http://localhost:8080` (Khách hàng: `customer1@fashion.vn` / `123456`; Quản trị: `admin@fashion.vn` / `123456`).
