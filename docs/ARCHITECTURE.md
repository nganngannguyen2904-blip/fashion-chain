# Kiến trúc Hệ thống Fashion Chain

## 1. Kiến trúc phân tầng (Layered Architecture)

```mermaid
flowchart TB
    Browser["Trình duyệt (Storefront & Admin UI)"]
    Browser -->|"HTTP / HTTPS + Cookie JWT + CSRF"| Sec["Spring Security Filter Chain + JwtAuthFilter"]
    Browser -->|"WebSocket STOMP"| WS["WebSocketConfig + StompAccessGuard"]
    Sec --> WebCtrl["Web Controllers (Thymeleaf SSR)"]
    Sec --> ApiCtrl["REST API Controllers (JSON)"]
    WS --> WsCtrl["ChatWsController"]
    WebCtrl --> Svc["Service Layer (@Transactional)"]
    ApiCtrl --> Svc
    WsCtrl --> Svc
    Svc --> Repo["Spring Data JPA Repositories"]
    Repo --> DB[("MySQL 8.0 / Flyway V1-V6")]
    Svc --> Cloud["Cloudinary Image Service"]
    Svc --> Pay["PaymentGateway (COD / VNPay HMAC-SHA512)"]
```

## 2. Nguyên tắc kiến trúc cốt lõi

1. **Tách biệt rõ trách nhiệm**: Controller chỉ nhận request, kiểm tra `@Valid`, gọi Service và trả view/JSON. Toàn bộ nghiệp vụ và kiểm tra quyền dữ liệu nằm ở Service.
2. **Bảo toàn nghiệp vụ chuỗi đa chi nhánh**:
   - `CartService` gắn từng dòng giỏ hàng với 1 chi nhánh có đủ tồn.
   - `OrderService.checkout()` nhóm theo chi nhánh, kiểm tra tồn toàn giỏ, khóa lượt voucher nguyên tử, trừ kho bằng `UPDATE ... WHERE quantity >= qty`, tạo 1 đơn cho mỗi chi nhánh, ghi sổ kho & lịch sử trạng thái trong cùng 1 transaction.
3. **Chống N+1 và `LazyInitializationException`**: `spring.jpa.open-in-view: false`; các truy vấn trang chi tiết/danh sách dùng `@EntityGraph` hoặc `join fetch`.
4. **Hợp nhất giao diện theo đối tượng dùng**:
   - Storefront dùng `templates/layout/base.html`.
   - Admin dùng `templates/layout/admin.html` tách biệt hoàn toàn.

## 3. Sơ đồ triển khai (Deployment Diagram)

Xem [docs/diagrams/deployment.mmd](diagrams/deployment.mmd).
