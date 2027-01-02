# Hướng dẫn Cài đặt & Triển khai Fashion Chain

## 1. Yêu cầu hệ thống
- **JDK 17 trở lên** (đã kiểm thử chạy tốt trên OpenJDK 21).
- **Apache Maven 3.9+**.
- **MySQL 8.0** (đang chạy ở `localhost:3306`).

## 2. Cấu hình Cơ sở Dữ liệu MySQL 8

### Cách A — Khởi tạo sạch kèm dữ liệu mẫu demo (Development)
```powershell
cmd /c "mysql -u root -p --default-character-set=utf8mb4 < database\schema.sql"
cmd /c "mysql -u root -p --default-character-set=utf8mb4 fashion_chain < database\data.sql"
```
> Dùng `cmd /c ... <` trên Windows để giữ chuẩn tiếng Việt UTF-8.

### Cách B — Để Flyway tự quản lý schema (Khuyên dùng cho nâng cấp / Production)
1. Tạo database rỗng `fashion_chain` (`CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci`).
2. Khi chạy `mvn spring-boot:run`, Flyway tự áp dụng lần lượt `V1` → `V7` mà **không xóa dữ liệu hiện có**.
3. Nếu nâng cấp từ CSDL cũ đã tạo bằng `schema.sql` phiên bản đầu, chạy bổ sung lệnh cập nhật check constraint trạng thái đơn hàng:
   ```sql
   ALTER TABLE orders DROP CHECK chk_orders_status;
   ALTER TABLE orders ADD CONSTRAINT chk_orders_status
     CHECK (status IN ('PENDING','CONFIRMED','PROCESSING','SHIPPING','DELIVERED','COMPLETED','CANCELLED'));
   ```

## 3. Tạo file cấu hình cục bộ
1. Sao chép `application-local.example.yml` thành `application-local.yml`.
2. Sinh `app.jwt.secret` bằng PowerShell:
   ```powershell
   [Convert]::ToBase64String((1..48 | % { Get-Random -Max 256 }))
   ```
3. Điền mật khẩu MySQL và JWT secret. Tùy chọn điền Cloudinary và VNPay Sandbox.

## 4. Chạy ứng dụng
- **Development**:
  ```powershell
  mvn spring-boot:run -Dspring-boot.run.profiles=dev
  ```
- **Nội dung demo** (sau khi nạp `data.sql` và đã chạy ứng dụng một lần để có cột `style`): ảnh theo màu, mô tả, 40 sản phẩm thêm. Nạp theo thứ tự, chạy lại vẫn an toàn:
  ```powershell
  cmd /c "mysql -u root -p --default-character-set=utf8mb4 fashion_chain < src\main\resources\db\demo\V100__demo_content.sql"
  cmd /c "mysql -u root -p --default-character-set=utf8mb4 fashion_chain < src\main\resources\db\demo\V101__more_products.sql"
  ```
  Lệnh cho macOS và cách xử lý lỗi nằm ở [README](../README.md).
- **Production** (trên HTTPS, sử dụng biến môi trường `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `JWT_SECRET`, `COOKIE_SECURE=true`):
  ```powershell
  mvn package -DskipTests
  java -jar target/fashion-chain-1.0.0.jar --spring.profiles.active=prod
  ```

## 5. Chạy kiểm thử tự động
```powershell
mvn clean test
```
Kiểm thử sử dụng H2 in-memory độc lập, không cần MySQL đang mở mật khẩu và không ảnh hưởng dữ liệu phát triển.
