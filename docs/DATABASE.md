# Thiết kế Cơ sở Dữ liệu Fashion Chain

## 1. Tổng quan

- Hệ quản trị chính: **MySQL 8.0** (`utf8mb4_unicode_ci`, InnoDB).
- Quản lý phiên bản schema: **Flyway** (`src/main/resources/db/migration/V1__...` đến `V7__...`).
- Kiểm tra khớp Entity: `spring.jpa.hibernate.ddl-auto: validate`.
- Môi trường kiểm thử tự động: H2 in-memory chế độ tương thích MySQL (`MODE=MySQL`), tách biệt hoàn toàn với CSDL phát triển.

## 2. Danh sách Migration (28 bảng)

| Phiên bản | File | Nội dung chính |
|-----------|------|----------------|
| V1 | `V1__init_schema.sql` | 12 bảng nền tảng: `store_branches`, `users`, `refresh_tokens`, `categories`, `products`, `product_variants`, `branch_inventory`, `cart_items`, `orders`, `order_items`, `notifications`, `chat_messages` |
| V2 | `V2__upgrade_branches_users_addresses.sql` | Mở rộng `store_branches`; thêm `user_addresses`, `password_reset_tokens` |
| V3 | `V3__upgrade_inventory_and_transfers.sql` | Mở rộng `branch_inventory` (reserved, threshold, alerted); thêm `inventory_transactions`, `stock_transfers`, `stock_transfer_items` |
| V4 | `V4__upgrade_catalog_wishlist_vouchers_reviews.sql` | Mở rộng `categories`, `products`; thêm `product_images`, `wishlists`, `vouchers`, `voucher_usages`, `reviews` |
| V5 | `V5__upgrade_orders_returns_payments_realtime.sql` | Mở rộng `orders`, `notifications`, `chat_messages`; thêm `order_status_history`, `payments`, `return_requests`, `return_items` |
| V6 | `V6__product_color_media.sql` | Thêm bảng `product_colors` (`UNIQUE(product_id, color_code)`); gắn FK `product_color_id` cho `product_variants` và `product_images` + cờ `active` cho `product_images` để quản lý ảnh động theo sản phẩm và màu sắc |
| V7 | `V7__product_style.sql` | Thêm cột `products.style` (`OFFICE`, `ACTIVE`, `DRESS`, `BASIC`) cho menu và bộ lọc theo phong cách. `schema.sql` dừng ở V6, Flyway tự chạy V7 khi mở ứng dụng |

## 3. Các ràng buộc toàn vẹn & Chỉ mục quan trọng

- `branch_inventory`: `UNIQUE(branch_id, variant_id)` và `CHECK(quantity >= 0)` đảm bảo không bao giờ âm kho.
- `wishlists`: `UNIQUE(user_id, product_id)` chống lưu trùng.
- `reviews`: `UNIQUE(user_id, product_id, order_id)` và `CHECK(rating BETWEEN 1 AND 5)` chống đánh giá lặp.
- `stock_transfers`: `CHECK(source_branch_id <> target_branch_id)` và cột `version` (optimistic locking) + câu `UPDATE ... WHERE status = :expected` chống cộng kho hai lần.
- `vouchers`: `UNIQUE(code)` và câu `UPDATE ... SET used_count = used_count + 1 WHERE max_uses IS NULL OR used_count < max_uses` chống dùng vượt lượt khi nhiều người checkout đồng thời.

Xem biểu đồ ERD đầy đủ tại [docs/diagrams/erd.mmd](diagrams/erd.mmd).
