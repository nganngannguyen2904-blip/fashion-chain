# NẾP (Fashion Chain)

Website bán quần áo cho chuỗi cửa hàng nhiều chi nhánh. Khách chọn màu, size rồi chọn chi nhánh còn hàng; nhân viên quản lý kho, đơn và điều chuyển hàng ở `/admin`.

Dữ liệu mẫu có 3 chi nhánh và 64 sản phẩm, chia 11 loại đồ, 4 phong cách.

| Phần | Công nghệ |
|---|---|
| Backend | Java 17 trở lên, Spring Boot 3.3.5, Spring Data JPA, Spring Security (JWT trong cookie HttpOnly) |
| Giao diện | Thymeleaf, Bootstrap 5.3, JavaScript thuần, GSAP và Lenis cho chuyển động |
| Database | MySQL 8, Flyway quản lý thay đổi bảng, H2 cho kiểm thử và chạy thử nhanh |
| Khác | WebSocket STOMP (chat, thông báo), Cloudinary (ảnh), VNPay sandbox, Chart.js |

## 1. Chạy thử trong 5 phút (không cần MySQL)

Dành cho người chỉ muốn xem trang chạy ra sao. Dữ liệu nằm trong bộ nhớ, tắt đi là mất. Cần JDK 17+ và Maven 3.9+.

1. Tạo file `application-local.yml` theo bước 3 của mục 2 (chỉ cần điền `app.jwt.secret`).
2. Chạy:

   ```powershell
   mvn spring-boot:run "-Dspring-boot.run.profiles=demo"
   ```

3. Mở <http://localhost:8080>, đăng nhập bằng tài khoản ở mục 5.

## 2. Cài đặt đầy đủ với MySQL

Cần JDK 17+, Maven 3.9+, MySQL 8 đang chạy ở `localhost:3306`. Kiểm tra bằng `java -version`, `mvn -version`, `mysql --version`. Chạy mọi lệnh ở thư mục gốc của project, theo đúng thứ tự dưới đây.

### Bước 1. Tạo bảng và nạp dữ liệu gốc

> `schema.sql` xóa bảng cũ rồi tạo lại. Nếu database `fashion_chain` của bạn đã có dữ liệu, bỏ qua bước 1 và làm từ bước 3.

Windows (PowerShell). Phải dùng `cmd /c`, vì PowerShell không hiểu dấu `<` và dễ làm hỏng tiếng Việt:

```powershell
cmd /c "mysql -u root -p --default-character-set=utf8mb4 < database\schema.sql"
cmd /c "mysql -u root -p --default-character-set=utf8mb4 fashion_chain < database\data.sql"
```

macOS (Terminal):

```bash
mysql -u root -p --default-character-set=utf8mb4 < database/schema.sql
mysql -u root -p --default-character-set=utf8mb4 fashion_chain < database/data.sql
```

### Bước 2. Tạo chuỗi bí mật JWT

Windows:

```powershell
[Convert]::ToBase64String((1..48 | % { Get-Random -Max 256 }))
```

macOS:

```bash
openssl rand -base64 48
```

### Bước 3. Tạo file cấu hình của riêng bạn

Sao chép `application-local.example.yml` thành `application-local.yml` ở cùng thư mục, rồi điền mật khẩu MySQL và chuỗi vừa tạo vào `app.jwt.secret`. File này đã nằm trong `.gitignore`, đừng commit nó.

Muốn dùng biến môi trường thay cho file thì có: `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `JWT_SECRET`. Cloudinary và VNPay để trống vẫn chạy được: ảnh tải lên lưu trong thư mục `uploads`, còn thanh toán VNPay chạy ở chế độ mô phỏng.

### Bước 4. Chạy ứng dụng lần đầu

```powershell
mvn spring-boot:run
```

Lần chạy này Flyway tự thêm các cột mới (hiện là cột `style` ở V7). Đợi trang <http://localhost:8080> mở được rồi mới làm bước 5, và cứ để ứng dụng chạy.

### Bước 5. Nạp nội dung mẫu (mở cửa sổ dòng lệnh thứ hai)

`V100` thêm ảnh theo màu và mô tả cho 24 sản phẩm đầu, `V101` thêm 40 sản phẩm và 5 loại đồ mới. Nạp theo thứ tự này.

Windows:

```powershell
cmd /c "mysql -u root -p --default-character-set=utf8mb4 fashion_chain < src\main\resources\db\demo\V100__demo_content.sql"
cmd /c "mysql -u root -p --default-character-set=utf8mb4 fashion_chain < src\main\resources\db\demo\V101__more_products.sql"
```

macOS:

```bash
mysql -u root -p --default-character-set=utf8mb4 fashion_chain < src/main/resources/db/demo/V100__demo_content.sql
mysql -u root -p --default-character-set=utf8mb4 fashion_chain < src/main/resources/db/demo/V101__more_products.sql
```

Tải lại trang là thấy đủ 64 sản phẩm. Chạy lại hai file này không sinh dữ liệu trùng.

### Khi gặp lỗi

| Hiện tượng | Cách xử lý |
|---|---|
| `Access denied for user 'root'` | Sai mật khẩu MySQL trong `application-local.yml` |
| Ứng dụng báo thiếu hoặc sai `app.jwt.secret` | Làm lại bước 2 và 3, chuỗi phải là Base64 của ít nhất 32 byte |
| Nạp `V101` báo `Unknown column 'style'` | Chưa làm bước 4. Chạy ứng dụng một lần rồi nạp lại |
| `Port 8080 was already in use` | `mvn spring-boot:run "-Dspring-boot.run.arguments=--server.port=8081"` |
| Windows không nhận lệnh `mysql` | Thêm `C:\Program Files\MySQL\MySQL Server 8.0\bin` vào biến `Path`, mở lại cửa sổ lệnh |
| Tiếng Việt thành dấu hỏi | Nạp thiếu `--default-character-set=utf8mb4`, làm lại từ bước 1 |

## 3. Cấu trúc thư mục

```
database/                     schema.sql và data.sql để tạo database lần đầu
docs/                         tài liệu chi tiết, sơ đồ, nguồn ảnh
tools/product-images/         script đổi màu ảnh (doi_mau.py) và ảnh gốc (anh-goc/)
src/main/java/com/fashionchain/
  controller/web/             trang khách hàng, thư mục con admin/ là trang quản trị
  controller/api/             API JSON (gợi ý tìm kiếm, xem nhanh, voucher, chat)
  service/                    nghiệp vụ: đặt hàng, tồn kho, điều chuyển, voucher
  repository/  entity/  dto/  truy vấn, bảng dữ liệu, dữ liệu vào ra
  security/  config/          đăng nhập, phân quyền, cấu hình
src/main/resources/
  db/migration/               thay đổi cấu trúc bảng (V1 đến V7), Flyway tự chạy
  db/demo/                    nội dung mẫu (V99 đến V101), chỉ profile demo tự nạp
  templates/                  giao diện Thymeleaf
  static/css, js, images/     CSS, JavaScript, ảnh
src/test/                     kiểm thử, có dữ liệu riêng trong src/test/resources/db/seed
```

Quy ước giao diện (màu, chữ, chuyển động) nằm ở [DESIGN.md](DESIGN.md).

## 4. Thêm sản phẩm hoặc ảnh mới

**Cách nhanh, chỉ cho máy bạn:** vào `/admin/products/new`, nhập màu, size, chọn loại đồ và phong cách, rồi tải ảnh lên cho từng màu.

**Cách để cả nhóm cùng có:** thêm vào dữ liệu mẫu.

1. **Chọn ảnh.** Lấy từ [Pexels](https://www.pexels.com/) và ghi lại link. Trang phục phải lịch sự: blazer, áo khoác có áo trong; không cổ sâu, không đồ ngắn hở. Mọi màu của một sản phẩm phải là cùng một mẫu áo, cùng bộ ảnh. Nếu Pexels chỉ có một màu thì đổi màu bằng script ở bước 3, hoặc chỉ bán một màu.
2. **Đặt tên ảnh:** `[danh-muc]-[ten-san-pham]-[mau]-[stt].jpg`, viết thường, không dấu, tỷ lệ 4:5, dưới 1 MB. Ví dụ `ao-so-mi-co-cuba-be-1.jpg`. Ảnh số 1 là ảnh chính. Mỗi màu cần ít nhất ảnh 1 và 2. Bỏ ảnh vào `src/main/resources/static/images/products/`.
3. **Đổi màu bằng script (nếu cần).** Cài `pip install numpy opencv-python`, đặt ảnh gốc vào `tools/product-images/anh-goc/`, thêm một mục trong `SP` của `doi_mau.py`, rồi chạy `python tools/product-images/doi_mau.py <mã>`. Mở ảnh ra xem kỹ, màu lem sang da hay nền thì bỏ màu đó.
4. **Thêm dữ liệu.** Chép `V101__more_products.sql` thành `V102__<noi_dung>.sql`, chỉ giữ mục 3 đến 7, thay bằng sản phẩm của bạn và đổi nhãn `demo-v101:` thành `demo-v102:`. Mục 3 là tên, giá, mô tả; mục 4 là màu. Biến thể, tồn kho ba chi nhánh và đường dẫn ảnh được tạo tự động từ `slug`, nên `slug` phải trùng phần `[danh-muc]-[ten-san-pham]` của tên ảnh.
5. **Nạp file** giống bước 5 của mục 2, mở trang sản phẩm bấm thử từng màu, rồi ghi link ảnh vào [docs/PRODUCT_IMAGES.md](docs/PRODUCT_IMAGES.md).

Các giá trị dùng trong file: phong cách `OFFICE`, `ACTIVE`, `DRESS`, `BASIC`; bảng size `TOP`, `BOTTOM`, `DRESS`, `OUTERWEAR`, `ACCESSORY` (một cỡ).

**Đổi cấu trúc bảng** thì thêm file `V8__...sql` vào `db/migration` và sửa entity cho khớp. Đừng sửa file V cũ đã chạy, Flyway sẽ báo lỗi ở máy người khác.

## 5. Tài khoản dùng thử

Mật khẩu chung là `123456`. Chỉ dùng trên máy cá nhân, không đưa dữ liệu mẫu lên máy chủ thật.

| Email | Vai trò | Phạm vi |
|---|---|---|
| `admin@fashion.vn` | Quản trị | Toàn chuỗi |
| `manager.hn@fashion.vn`, `manager.dn@fashion.vn`, `manager.hcm@fashion.vn` | Quản lý chi nhánh | Hà Nội, Đà Nẵng, TP.HCM |
| `staff.hn@fashion.vn`, `staff.hcm@fashion.vn` | Nhân viên | Hà Nội, TP.HCM |
| `customer1@fashion.vn`, `customer2@fashion.vn` | Khách hàng | Mua hàng |

Nhân viên và quản trị không đặt hàng được, muốn thử mua thì đăng nhập bằng tài khoản khách.

## 6. Kiểm thử

```powershell
mvn test
```

Bộ kiểm thử có 183 bài, chạy trên H2 nên không cần MySQL và không đụng dữ liệu của bạn. Chạy riêng một lớp: `mvn test "-Dtest=ProductFilterTest"`.

Kiểm tra giao diện bằng Playwright CLI (cần Node.js), khi ứng dụng đang chạy:

```powershell
npm install -g @playwright/cli@latest
playwright-cli open http://localhost:8080
playwright-cli snapshot
playwright-cli console
playwright-cli close
```

Trước khi gửi code, nên tự đi qua: trang chủ, menu Phong cách và Loại đồ, lọc, tìm kiếm, đổi màu ở trang sản phẩm, thêm vào giỏ, thanh toán. Console không được có lỗi đỏ.

## 7. Tài liệu thêm

[Cài đặt và triển khai](docs/INSTALLATION.md) · [Hướng dẫn sử dụng](docs/USER_GUIDE.md) · [Kiến trúc](docs/ARCHITECTURE.md) · [Database](docs/DATABASE.md) · [Bảo mật](docs/SECURITY.md) · [Kiểm thử](docs/TESTING.md) · [Danh sách tính năng](docs/FEATURE_MATRIX.md) · [Nguồn ảnh](docs/PRODUCT_IMAGES.md) · [Sơ đồ](docs/diagrams/)
