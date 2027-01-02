# Fashion Chain Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Website bán quần áo chuỗi nhiều chi nhánh (đồ án môn học) kèm `schema.sql`, `data.sql`, tài liệu `.docx`.

**Architecture:** Spring Boot MVC phân tầng Controller (web → Thymeleaf, api → JSON) → Service (`@Transactional`) → Repository (Spring Data JPA) → MySQL. Một `JwtAuthFilter` đọc JWT từ cookie `ACCESS_TOKEN` hoặc header Bearer. WebSocket STOMP đẩy chat/thông báo; Cloudinary lưu ảnh.

**Tech Stack:** Spring Boot 3.3.x, Java 17, Maven, MySQL 8, Thymeleaf + thymeleaf-extras-springsecurity6, Bootstrap 5 + Chart.js (CDN), jjwt 0.12.x, cloudinary-http5 2.x, Lombok, JUnit 5 + Mockito.

**Spec:** `docs/superpowers/specs/2026-12-19-fashion-chain-design.md`

**Execution:** người dùng ra lệnh "Thực thi Phase X" → làm inline (superpowers:executing-plans), dừng sau mỗi Phase để duyệt.

## Global Constraints
- Package gốc `com.fashionchain`; artifact `fashion-chain`.
- Role: `ADMIN, BRANCH_MANAGER, STAFF, CUSTOMER` (enum `Role`, cột `users.role`, 1 role/user).
- OrderStatus: `PENDING, CONFIRMED, SHIPPING, COMPLETED, CANCELLED`. Hủy chỉ từ PENDING/CONFIRMED, hoàn kho.
- Access token 15 phút (cookie HttpOnly `ACCESS_TOKEN`, SameSite=Lax); refresh 7 ngày (cookie `REFRESH_TOKEN`, path `/auth`), lưu bảng `refresh_tokens`, rotate khi refresh, revoke khi logout.
- 1 đơn = 1 chi nhánh. Không tách đơn.
- `spring.jpa.hibernate.ddl-auto: validate`; schema chỉ từ `database/schema.sql`.
- Secret không hard-code: `application.yml` đọc `${DB_URL}`, `${DB_USERNAME}`, `${DB_PASSWORD}`, `${JWT_SECRET}`, `${CLOUDINARY_CLOUD_NAME}`, `${CLOUDINARY_API_KEY}`, `${CLOUDINARY_API_SECRET}` (có default cho DB local).
- DTO là `record` + `static from(Entity)`; không MapStruct.
- Tiền: `BigDecimal`, cột `DECIMAL(12,0)` (VND).
- Giao diện tiếng Việt.

## Review Focus
1. Hai khách đặt cùng biến thể cuối cùng ở cùng chi nhánh → chỉ một đơn thành công, kho không âm (Task 4.2 `checkout_concurrentLastItem_onlyOneSucceeds`).
2. Refresh token đã dùng (đã rotate) bị gửi lại → 401, không cấp token mới (Task 2.1 `refresh_revokedToken_rejected`).
3. STAFF chi nhánh A gọi đổi trạng thái đơn của chi nhánh B → 403 (Task 4.3 `updateStatus_otherBranch_forbidden`).
4. Upload file không phải ảnh hoặc > 5MB → báo lỗi trên form, không gọi Cloudinary (Task 3.2 `upload_nonImage_rejected`).
5. Thêm vào giỏ số lượng ≤ 0 hoặc vượt tổng tồn mọi chi nhánh → lỗi validation (Task 4.1 `addItem_invalidQuantity_rejected`).

---

## Phase 1 — DB & Entities

### Task 1.1: Khung dự án + schema + entities
**Files:** Create `pom.xml`, `src/main/resources/application.yml`, `FashionChainApplication.java`, `database/schema.sql`, `entity/*.java`, `entity/enums/{Role,OrderStatus}.java`, `repository/*Repository.java`, `docs/diagrams/{architecture,erd}.mmd`. Test: `FashionChainApplicationTests` (context load, profile `test` trỏ MySQL local).

**Interfaces — Produces:** Entities `User, RefreshToken, StoreBranch, Category, Product, ProductVariant, BranchInventory, CartItem, Order, OrderItem, Notification, ChatMessage` đúng bảng/cột trong ERD spec (bảng `orders` map entity `Order` bằng `@Table(name="orders")`). Repositories:
- `UserRepository.findByEmail(String): Optional<User>`, `existsByEmail(String): boolean`
- `RefreshTokenRepository.findByToken(String): Optional<RefreshToken>`, `@Modifying revokeAllByUserId(Long)`
- `BranchInventoryRepository.findByVariantIdAndBranchId(Long,Long): Optional<BranchInventory>`, `@Modifying @Query int decreaseStock(Long branchId, Long variantId, int qty)` (UPDATE ... WHERE quantity >= qty), `@Modifying int increaseStock(Long branchId, Long variantId, int qty)`, `findByBranchId(Long, Pageable)`
- `ProductRepository.findBySlugAndActiveTrue(String)`, `search(String keyword, Long categoryId, Pageable)`
- `CartItemRepository.findByUserId(Long)`, `findByUserIdAndVariantId(Long,Long)`, `deleteByUserId(Long)`
- `OrderRepository.findByUserIdOrderByCreatedAtDesc(Long, Pageable)`, `findByBranchId(Long, Pageable)`, `revenueByBranch(LocalDateTime from, LocalDateTime to): List<BranchRevenueView>` (chỉ COMPLETED)
- `NotificationRepository.findTop20ByUserIdOrderByCreatedAtDesc(Long)`, `countByUserIdAndReadFalse(Long)`
- `ChatMessageRepository.findByCustomerIdOrderByCreatedAtAsc(Long)`, `findLatestPerCustomer()` (danh sách hội thoại cho staff)

- [ ] Viết `schema.sql` (InnoDB, utf8mb4, FK, UNIQUE `(branch_id, variant_id)`, `(user_id, variant_id)`, CHECK `quantity >= 0`).
- [ ] Viết entities + repositories; `LAZY` cho mọi `@ManyToOne`.
- [ ] Import schema vào MySQL `fashion_chain`; chạy `mvn test` → context load PASS (validate không lỗi).

### Task 1.2: Dữ liệu mẫu
**Files:** Create `database/data.sql`.
- [ ] 3 chi nhánh (Hà Nội, Đà Nẵng, TP.HCM); 6 danh mục; 24 sản phẩm; mỗi SP 2 màu × 3 size; tồn kho mỗi biến thể × chi nhánh (một số = 0 để demo thiếu hàng); ảnh = URL Cloudinary demo công khai.
- [ ] Tài khoản (mật khẩu chung `123456`, BCrypt hash sinh bằng `BCryptPasswordEncoder` thật): `admin@fashion.vn` ADMIN; `manager.hn@`, `manager.dn@`, `manager.hcm@` BRANCH_MANAGER; `staff.hn@`, `staff.hcm@` STAFF; `customer1@`, `customer2@` CUSTOMER (domain `fashion.vn`).
- [ ] 10 đơn mẫu đủ trạng thái, rải 3 chi nhánh, vài tháng gần nhất (cho biểu đồ).
- [ ] Import → app chạy; `SELECT COUNT(*)` khớp.

## Phase 2 — Security JWT

### Task 2.1: JwtService + AuthService
**Files:** Create `security/{JwtService,JwtAuthFilter,CustomUserDetailsService,AuthCookies}.java`, `service/AuthService.java`, `dto/{RegisterRequest,LoginRequest,AuthTokens}.java`, `exception/{BusinessException,GlobalExceptionHandler}.java`. Test: `JwtServiceTest`, `AuthServiceTest`.

**Produces:**
- `JwtService.generateAccessToken(User): String` (claims `sub`=email, `role`, `branchId`), `parseEmail(String): String` (ném `JwtException` khi sai/hết hạn)
- `AuthService.register(RegisterRequest): User` (role CUSTOMER), `login(LoginRequest): AuthTokens`, `refresh(String refreshToken): AuthTokens`, `logout(String refreshToken): void`
- `record AuthTokens(String accessToken, String refreshToken)`
- `AuthCookies.write(HttpServletResponse, AuthTokens)`, `clear(HttpServletResponse)`
- Principal: `record AppUserDetails(Long id, String email, Role role, Long branchId)` (trong `security/`), dựng từ claims JWT, không query DB mỗi request.

- [ ] Test `JwtServiceTest`: `generate_thenParse_returnsEmail`, `expiredToken_throws`, `tamperedToken_throws`.
- [ ] Test `AuthServiceTest`: `register_duplicateEmail_throws`, `login_wrongPassword_throws`, `refresh_rotatesToken` (token cũ `revoked=true`, token mới khác), `refresh_revokedToken_rejected`, `logout_revokesToken`.
- [ ] Chạy → FAIL; implement; chạy → PASS.

### Task 2.2: SecurityConfig + trang đăng nhập
**Files:** Create `config/SecurityConfig.java`, `controller/web/AuthController.java`, `controller/api/AuthApiController.java`, `templates/auth/{login,register}.html`, `templates/layout/base.html`.
- Stateless, CSRF bật cho form Thymeleaf (cookie CSRF repo), tắt cho `/api/**`.
- Quy tắc: `/`, `/products/**`, `/auth/**`, static → permitAll; `/admin/**` → ADMIN|BRANCH_MANAGER|STAFF; `/admin/branches/**`, `/admin/users/**` → ADMIN; `/cart/**`, `/orders/**` → CUSTOMER.
- Chưa đăng nhập vào trang web → redirect `/auth/login`; `/api/**` → 401 JSON. Access hết hạn mà có refresh cookie → filter tự refresh (một lần) rồi tiếp tục.
- [ ] Test `@WebMvcTest SecurityRulesTest`: `customer_cannotAccessAdmin_403`, `anonymous_api_401`, `staff_canAccessAdminOrders`.
- [ ] Chạy thủ công: đăng nhập 4 role, đăng xuất.

## Phase 3 — Cloudinary & Sản phẩm/Chi nhánh/Kho

### Task 3.1: CRUD chi nhánh, danh mục
**Files:** `service/{BranchService,CategoryService}.java`, `controller/web/admin/{BranchAdminController,CategoryAdminController}.java`, templates `admin/branches/*`, `admin/categories/*`.
- [ ] Test `BranchServiceTest.deactivate_branchWithPendingOrders_throws`. Implement. PASS.

### Task 3.2: ImageService (Cloudinary)
**Files:** `config/CloudinaryConfig.java`, `service/ImageService.java`. Test `ImageServiceTest`.
**Produces:** `ImageService.upload(MultipartFile, String folder): UploadedImage(String url, String publicId)`, `delete(String publicId)`.
- [ ] Test `upload_nonImage_rejected`, `upload_over5MB_rejected` (mock `Cloudinary`, verify không gọi `uploader().upload`). Implement (kiểm `contentType` bắt đầu `image/`, size ≤ 5MB). PASS.

### Task 3.3: Sản phẩm + biến thể + tồn kho
**Files:** `service/{ProductService,InventoryService}.java`, `controller/web/admin/{ProductAdminController,InventoryAdminController}.java`, `controller/web/ShopController.java`, templates `admin/products/*`, `admin/inventory/*`, `shop/{list,detail}.html`, `dto/{ProductForm,VariantForm,ProductDetailView}.java`, `controller/web/ProfileController.java` (avatar).
**Produces:** `InventoryService.setQuantity(AppUserDetails actor, Long branchId, Long variantId, int qty)`; `InventoryService.stockByBranch(Long variantId): Map<Long,Integer>`; `ProductService.create/update(ProductForm, MultipartFile)`; sửa ảnh → xóa ảnh cũ trên Cloudinary.
- [ ] Test `InventoryServiceTest`: `manager_setOwnBranch_ok`, `manager_setOtherBranch_forbidden`, `negativeQuantity_rejected`. Implement. PASS.
- [ ] Thủ công: tạo SP có ảnh; trang chi tiết chọn màu/size hiện tồn theo chi nhánh.

## Phase 4 — Giỏ hàng / Đơn hàng / Thống kê

### Task 4.1: CartService
**Files:** `service/CartService.java`, `controller/web/CartController.java`, `templates/cart/index.html`, `static/js/cart.js`.
**Produces:** `addItem(Long userId, Long variantId, int qty)`, `updateQuantity(...)`, `remove(Long userId, Long variantId)`, `view(Long userId): CartView(List<CartLine>, BigDecimal total)`.
- [ ] Test `addItem_sameVariant_mergesQuantity`, `addItem_invalidQuantity_rejected`. Implement. PASS.

### Task 4.2: OrderService.checkout
**Files:** `service/OrderService.java`, `dto/{CheckoutRequest,OrderView}.java`, `controller/web/OrderController.java`, templates `order/{checkout,list,detail}.html`. Test `OrderServiceTest`.
**Produces:** `checkout(Long userId, CheckoutRequest req /*branchId nullable, ship info, note*/): Order`; `cancelByCustomer(Long userId, Long orderId)`.
Thuật toán chọn chi nhánh:
```
candidates = req.branchId != null ? [req.branchId] : all active branches ordered by id
for b in candidates: if every cart line has stock(b, variant) >= qty → chosen = b; break
none → BusinessException("Không chi nhánh nào đủ hàng: " + danh sách món thiếu tại chi nhánh có nhiều nhất)
for line: decreaseStock(b, v, q) == 0 → throw (rollback cả đơn)
save order (code "FC" + yyMMdd + 4 số ngẫu nhiên, snapshot tên/màu/size/giá) ; clear cart ; notify staff of branch
```
- [ ] Tests: `checkout_preferredBranchHasStock_usesIt`, `checkout_noPreference_picksFirstFullBranch`, `checkout_noBranchHasAll_throwsWithMissingItems`, `checkout_emptyCart_throws`, `cancel_restoresStock`, `cancel_shippingOrder_rejected`, `checkout_concurrentLastItem_onlyOneSucceeds` (`@SpringBootTest` + 2 thread, MySQL test DB).
- [ ] Implement. PASS.

### Task 4.3: Xử lý đơn (staff/manager) + thống kê
**Files:** `service/StatsService.java`, `controller/web/admin/{OrderAdminController,DashboardController}.java`, templates `admin/orders/*`, `admin/dashboard.html`.
**Produces:** `OrderService.updateStatus(AppUserDetails actor, Long orderId, OrderStatus next)` (chỉ chuyển tiến 1 bước hoặc CANCELLED); `StatsService.revenueByBranch(from, to)`, `revenueByMonth(Long branchIdOrNull, int year)`.
- [ ] Tests: `updateStatus_validTransition_ok`, `updateStatus_skipStep_rejected`, `updateStatus_otherBranch_forbidden`, `admin_canUpdateAnyBranch`.
- [ ] Implement. PASS. Dashboard: thẻ tổng doanh thu/đơn, bar chart theo chi nhánh, line chart theo tháng (manager tự lọc branch mình).

## Phase 5 — WebSocket

### Task 5.1: Thông báo
**Files:** `config/WebSocketConfig.java`, `websocket/JwtHandshakeInterceptor.java`, `service/NotificationService.java`, `static/js/ws-client.js`, fragment chuông trong `layout/base.html`.
**Produces:** `NotificationService.notify(Long userId, String message, String link)` (lưu DB + `convertAndSendToUser(email, "/queue/notifications", dto)`); `notifyBranchStaff(Long branchId, ...)`. Gọi từ `OrderService.checkout` và `updateStatus`.
- [ ] Test `NotificationServiceTest.notify_savesAndSends` (mock `SimpMessagingTemplate`). PASS.
- [ ] Thủ công 2 trình duyệt: staff đổi trạng thái → khách thấy chuông +1 ngay.

### Task 5.2: Chat
**Files:** `websocket/ChatWsController.java`, `service/ChatService.java`, `controller/web/ChatController.java`, templates `chat/{customer,staff}.html`, `static/js/chat.js`.
**Produces:** `@MessageMapping("/chat.send") ChatPayload(Long customerId, String content)`; khách chỉ gửi vào hội thoại của chính mình; staff/manager/admin gửi vào bất kỳ; broadcast `/topic/chat.{customerId}`. Nội dung 1–1000 ký tự, escape khi render (`th:text`).
- [ ] Test `ChatServiceTest.customer_sendToOtherConversation_forbidden`, `emptyContent_rejected`. PASS.
- [ ] Thủ công: chat 2 chiều, reload còn lịch sử.

## Phase 6 — Hoàn thiện giao diện
**Files:** `templates/layout/base.html`, `templates/index.html`, `static/css/app.css`.
- [ ] Trang chủ (banner, SP mới, danh mục), navbar theo role (`sec:authorize`), sidebar admin, phân trang, flash message, trang lỗi 403/404.
- [ ] Đi qua mọi trang với 4 role; ghi danh sách màn hình cần chụp cho tài liệu.

## Phase 7 — Tài liệu
**Files:** `README.md`, `docs/diagrams/*.mmd` (sequence cho: đăng ký/đăng nhập, refresh, upload ảnh, checkout, cập nhật trạng thái + thông báo, chat), `docs/HuongDan_DoAn.docx` (skill docx).
- [ ] `.docx`: 1 Kiến trúc · 2 Từng chức năng (sequence Mermaid, trích code có chú thích, mô tả giao diện + vị trí chụp ảnh) · 3 Setup (JDK 17, Maven, import SQL, biến môi trường, `mvn spring-boot:run`, tài khoản mẫu) · Phụ lục Datasheet AI (prompt, mục đích, kết quả).
- [ ] Mở `.docx` kiểm tra mục lục và đủ mục; `mvn test` toàn bộ PASS.
