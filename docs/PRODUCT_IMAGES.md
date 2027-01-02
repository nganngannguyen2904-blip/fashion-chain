# Ảnh sản phẩm demo: nguồn và cách tạo màu

Mỗi sản phẩm chỉ dùng một bộ ảnh gốc của đúng một mẫu. Các màu còn lại do `tools/product-images/doi_mau.py` tạo ra bằng cách đổi màu vùng trang phục, nên mọi màu có cùng người mẫu, cùng dáng, cùng góc chụp. Riêng bomber đen (21) dùng ảnh chụp áo đen thật nên khác người mẫu.

- Ảnh gốc: `tools/product-images/anh-goc/` (gồm cả ảnh cũ không còn dùng). Ảnh hiển thị: `src/main/resources/static/images/products/`, tên theo mẫu `[danh-muc]-[ten-san-pham]-[mau]-[stt].jpg`, tỷ lệ 4:5.
- Tạo lại toàn bộ: `python tools/product-images/doi_mau.py`. Chỉ một vài sản phẩm: thêm mã, ví dụ `python tools/product-images/doi_mau.py 20 24`. Cần `numpy`, `opencv-python` và `scipy`.
- Ảnh `-1` của màu đầu tiên là ảnh đại diện (`products.image_url`). Mỗi ảnh gắn với màu qua `product_images.product_color_id`.
- Nguồn: [Pexels](https://www.pexels.com/license/), được dùng miễn phí và chỉnh sửa. Áo thun Raglan (4) là ảnh studio có sẵn trong project.

Cột "Số khung" bằng 2 nghĩa là chỉ có một ảnh của mẫu đó, ảnh thứ hai là khung cắt cận từ cùng ảnh.

| # | Sản phẩm | Ảnh gốc | Nguồn | Màu giữ nguyên | Màu đổi bằng script | Số khung |
|---|---|---|---|---|---|---|
| 1 | Áo thun cotton cổ tròn | `ao-thun-basic-cotton-trang-2.jpg` | [pexels.com/photo/8217461](https://www.pexels.com/photo/8217461/) | trang | den | 2 |
| 2 | Áo thun rộng in hình | `ao-thun-oversize-graphic-den-2.jpg` | [pexels.com/photo/12922529](https://www.pexels.com/photo/12922529/) | den | xam | 2 |
| 3 | Áo polo vải pique | `ao-thun-polo-pique-trang-2.jpg` | [pexels.com/photo/36701796](https://www.pexels.com/photo/36701796/) | trang | xanh-navy | 1 |
| 3 | Áo polo vải pique | `ao-thun-polo-pique-trang-1.jpg` | [pexels.com/photo/36701795](https://www.pexels.com/photo/36701795/) | trang | xanh-navy | 1 |
| 4 | Áo thun tay raglan | `ao-thun-raglan-the-thao-xam-1.jpg` | `images/demo/p04-raglan-xam-1.jpg` (ảnh có sẵn) | xam | do | 1 |
| 4 | Áo thun tay raglan | `ao-thun-raglan-the-thao-xam-2.jpg` | `images/demo/p04-raglan-xam-2.jpg` (ảnh có sẵn) | xam | do | 1 |
| 4 | Áo thun tay raglan | `ao-thun-raglan-the-thao-xam-3.jpg` | `images/demo/p04-raglan-xam-3.jpg` (ảnh có sẵn) | xam | do | 1 |
| 4 | Áo thun tay raglan | `ao-thun-raglan-the-thao-xam-4.jpg` | `images/demo/p04-raglan-xam-4.jpg` (ảnh có sẵn) | xam | do | 1 |
| 5 | Sơ mi Oxford dài tay | `ao-so-mi-oxford-dai-tay-xanh-nhat-2.jpg` | [pexels.com/photo/1043148](https://www.pexels.com/photo/1043148/) | xanh-nhat | trang | 2 |
| 6 | Sơ mi linen cổ tàu | `ao-so-mi-linen-co-tau-trang-2.jpg` | [pexels.com/photo/37166938](https://www.pexels.com/photo/37166938/) | trang | be | 1 |
| 6 | Sơ mi linen cổ tàu | `ao-so-mi-linen-co-tau-trang-1.jpg` | [pexels.com/photo/37166936](https://www.pexels.com/photo/37166936/) | trang | be | 1 |
| 7 | Sơ mi flannel kẻ caro | `ao-so-mi-ke-caro-flannel-do-1.jpg` | [pexels.com/photo/4507154](https://www.pexels.com/photo/4507154/) | do | xanh-la | 2 |
| 8 | Sơ mi lụa nữ | `ao-so-mi-lua-nu-goc-1.jpg` | [pexels.com/photo/17984670](https://www.pexels.com/photo/17984670/) | kem | hong | 2 |
| 9 | Quần jeans dáng ôm | `quan-jeans-slim-fit-xanh-dam-1.jpg` | [pexels.com/photo/39457759](https://www.pexels.com/photo/39457759/) | xanh-dam | den | 2 |
| 10 | Quần jeans ống đứng | `quan-jeans-straight-xanh-nhat-1.jpg` | [pexels.com/photo/17515363](https://www.pexels.com/photo/17515363/) | xanh-nhat | xanh-dam | 2 |
| 11 | Quần jeans baggy | `quan-jeans-baggy-xanh-nhat-1.jpg` | [pexels.com/photo/10400987](https://www.pexels.com/photo/10400987/) | xanh-nhat | xam | 2 |
| 12 | Quần jeans rách gối | `quan-jeans-rach-goi-goc-1.jpg` | [pexels.com/photo/30710037](https://www.pexels.com/photo/30710037/) | không | xanh-dam, den | 2 |
| 13 | Quần chinos kaki | `quan-kaki-chinos-be-1.jpg` | [pexels.com/photo/15471821](https://www.pexels.com/photo/15471821/) | be | xanh-navy | 2 |
| 14 | Quần jogger kaki | `quan-kaki-jogger-reu-1.jpg` | [pexels.com/photo/8377395](https://www.pexels.com/photo/8377395/) | reu | den | 1 |
| 14 | Quần jogger kaki | `quan-kaki-jogger-reu-2.jpg` | [pexels.com/photo/8377394](https://www.pexels.com/photo/8377394/) | reu | den | 1 |
| 15 | Quần short kaki | `quan-kaki-quan-short-kaki-be-1.jpg` | [pexels.com/photo/9623623](https://www.pexels.com/photo/9623623/) | không | be, xam | 2 |
| 16 | Quần kaki ống suông | `quan-kaki-ong-suong-nau-1.jpg` | [pexels.com/photo/33041362](https://www.pexels.com/photo/33041362/) | nau | den | 2 |
| 17 | Đầm hoa tay dài | `vay-dam-dam-hoa-vintage-goc-1.jpg` | [pexels.com/photo/7089704](https://www.pexels.com/photo/7089704/) | vang | xanh | 2 |
| 18 | Đầm suông công sở | `vay-dam-dam-suong-cong-so-goc-1.jpg` | [pexels.com/photo/9558236](https://www.pexels.com/photo/9558236/) | không | den, be | 1 |
| 18 | Đầm suông công sở | `vay-dam-dam-suong-cong-so-goc-2.jpg` | [pexels.com/photo/9558904](https://www.pexels.com/photo/9558904/) | không | den, be | 1 |
| 19 | Chân váy chữ A xếp ly | `vay-dam-chan-vay-chu-a-goc-1.jpg` | [pexels.com/photo/4690501](https://www.pexels.com/photo/4690501/) | không | den, kem | 2 |
| 20 | Đầm maxi đi biển | `vay-dam-dam-maxi-di-bien-trang-1.jpg` | [pexels.com/photo/18583744](https://www.pexels.com/photo/18583744/) | trang | hong | 1 |
| 20 | Đầm maxi đi biển | `vay-dam-dam-maxi-di-bien-trang-2.jpg` | [pexels.com/photo/18583746](https://www.pexels.com/photo/18583746/) | trang | hong | 1 |
| 21 | Áo khoác bomber | `ao-khoac-bomber-reu-1.jpg` | [pexels.com/photo/17016359](https://www.pexels.com/photo/17016359/) | reu | không | 2 |
| 21 | Áo khoác bomber | `ao-khoac-bomber-den-1.jpg` | ảnh có sẵn trong project | den | không | 2 |
| 22 | Áo khoác jeans | `ao-khoac-jeans-goc-1.jpg` | [pexels.com/photo/2525553](https://www.pexels.com/photo/2525553/) | xanh-nhat | xanh-dam | 2 |
| 23 | Áo khoác gió 2 lớp | `ao-khoac-gio-2-lop-xanh-navy-1.jpg` | [pexels.com/photo/33126357](https://www.pexels.com/photo/33126357/) | xanh-navy | den | 2 |
| 24 | Blazer nữ một hàng cúc | `ao-khoac-ao-blazer-basic-goc-1.jpg` | [pexels.com/photo/12951783](https://www.pexels.com/photo/12951783/) | be | den | 2 |
| 25 | Áo thun trơn dáng rộng | `ao-thun-oversize-tron-goc-1.jpg` | [pexels.com/photo/39457678](https://www.pexels.com/photo/39457678/) | trang | xanh-nhat | 2 |
| 26 | Áo polo cotton dáng rộng | `ao-thun-polo-cotton-goc-1.jpg` | [pexels.com/photo/16962363](https://www.pexels.com/photo/16962363/) | trang | reu | 2 |
| 27 | Áo thun nữ cổ tròn | `ao-thun-nu-co-tron-goc-1.jpg` | [pexels.com/photo/9558684](https://www.pexels.com/photo/9558684/) | không | den, do | 2 |
| 28 | Sơ mi nam cổ cài cúc | `ao-so-mi-nam-cong-so-goc-1.jpg` | [pexels.com/photo/14072176](https://www.pexels.com/photo/14072176/) | trang | xanh-nhat | 2 |
| 29 | Sơ mi linen kẻ sọc | `ao-so-mi-linen-ke-soc-goc-1.jpg` | [pexels.com/photo/7129366](https://www.pexels.com/photo/7129366/) | xanh | không | 2 |
| 30 | Sơ mi cổ Cuba | `ao-so-mi-co-cuba-goc-1.jpg` | [pexels.com/photo/17251247](https://www.pexels.com/photo/17251247/) | be | reu | 2 |
| 31 | Sơ mi nữ cổ nơ | `ao-so-mi-nu-co-no-goc-1.jpg` | [pexels.com/photo/37039698](https://www.pexels.com/photo/37039698/) | do-do | không | 2 |
| 32 | Sơ mi cộc tay cúc gỗ | `ao-so-mi-coc-tay-goc-1.jpg` | [pexels.com/photo/11576958](https://www.pexels.com/photo/11576958/) | den | xanh-navy | 2 |
| 33 | Blazer nữ dáng rộng | `vest-blazer-nu-dang-rong-goc-1.jpg` | [pexels.com/photo/26953100](https://www.pexels.com/photo/26953100/) | den | không | 2 |
| 34 | Blazer nữ một cúc | `vest-blazer-nu-mot-cuc-goc-1.jpg` | [pexels.com/photo/7580822](https://www.pexels.com/photo/7580822/) | xanh-navy | den | 2 |
| 35 | Vest nam dáng ôm | `vest-blazer-nam-slim-fit-goc-1.jpg` | [pexels.com/photo/34299192](https://www.pexels.com/photo/34299192/) | xam | xanh-navy | 2 |
| 36 | Vest nam vải kẻ mờ | `vest-blazer-nam-co-dien-goc-1.jpg` | [pexels.com/photo/28943401](https://www.pexels.com/photo/28943401/) | xam | không | 2 |
| 37 | Blazer nam kiểu thường ngày | `vest-blazer-nam-dang-thuong-goc-1.jpg` | [pexels.com/photo/14391921](https://www.pexels.com/photo/14391921/) | xanh-navy | không | 2 |
| 38 | Hoodie nỉ dày | `hoodie-ni-tron-goc-1.jpg` | [pexels.com/photo/6311480](https://www.pexels.com/photo/6311480/) | be | xam | 2 |
| 39 | Hoodie trơn túi trước | `hoodie-basic-goc-1.jpg` | [pexels.com/photo/8217308](https://www.pexels.com/photo/8217308/) | trang | den | 2 |
| 40 | Hoodie in chữ sau lưng | `hoodie-in-lung-goc-1.jpg` | [pexels.com/photo/20487214](https://www.pexels.com/photo/20487214/) | nau | không | 2 |
| 41 | Áo trench coat dáng dài | `ao-khoac-trench-coat-goc-1.jpg` | [pexels.com/photo/9968422](https://www.pexels.com/photo/9968422/) | be | không | 1 |
| 41 | Áo trench coat dáng dài | `ao-khoac-trench-coat-goc-2.jpg` | [pexels.com/photo/9968534](https://www.pexels.com/photo/9968534/) | be | không | 1 |
| 41 | Áo trench coat dáng dài | `ao-khoac-trench-coat-goc-3.jpg` | [pexels.com/photo/9968493](https://www.pexels.com/photo/9968493/) | be | không | 1 |
| 42 | Cardigan len vặn thừng | `ao-khoac-cardigan-len-goc-1.jpg` | [pexels.com/photo/9901577](https://www.pexels.com/photo/9901577/) | xanh-la | xanh-navy | 1 |
| 42 | Cardigan len vặn thừng | `ao-khoac-cardigan-len-goc-2.jpg` | [pexels.com/photo/9901578](https://www.pexels.com/photo/9901578/) | xanh-la | xanh-navy | 1 |
| 43 | Quần jeans nữ cạp cao | `quan-jeans-ong-dung-cap-cao-goc-1.jpg` | [pexels.com/photo/17745134](https://www.pexels.com/photo/17745134/) | xanh-nhat | xam | 1 |
| 43 | Quần jeans nữ cạp cao | `quan-jeans-ong-dung-cap-cao-goc-2.jpg` | [pexels.com/photo/17781140](https://www.pexels.com/photo/17781140/) | xanh-nhat | xam | 1 |
| 44 | Quần jeans nam dáng vừa | `quan-jeans-nam-regular-goc-1.jpg` | [pexels.com/photo/9775494](https://www.pexels.com/photo/9775494/) | xanh-dam | den | 2 |
| 45 | Quần túi hộp | `quan-kaki-tui-hop-goc-1.jpg` | [pexels.com/photo/11716436](https://www.pexels.com/photo/11716436/) | reu | den | 2 |
| 46 | Quần cạp chun dây rút | `quan-kaki-cap-chun-goc-1.jpg` | [pexels.com/photo/17135748](https://www.pexels.com/photo/17135748/) | be | nau | 2 |
| 47 | Quần âu nữ cạp cao | `quan-au-nu-cap-cao-goc-1.jpg` | [pexels.com/photo/7861089](https://www.pexels.com/photo/7861089/) | den | không | 2 |
| 48 | Quần tây nam ống côn | `quan-au-nam-ong-con-goc-1.jpg` | [pexels.com/photo/28938770](https://www.pexels.com/photo/28938770/) | den | không | 2 |
| 49 | Quần âu nữ xếp ly | `quan-au-nu-xep-ly-goc-1.jpg` | [pexels.com/photo/29734035](https://www.pexels.com/photo/29734035/) | xam | không | 2 |
| 50 | Quần âu nữ ống suông | `quan-au-nu-ong-suong-goc-1.jpg` | [pexels.com/photo/11545747](https://www.pexels.com/photo/11545747/) | den | không | 2 |
| 51 | Chân váy bút chì | `chan-vay-but-chi-goc-1.jpg` | [pexels.com/photo/6077795](https://www.pexels.com/photo/6077795/) | den | không | 2 |
| 52 | Chân váy xếp ly loang màu | `chan-vay-xep-ly-loang-mau-goc-1.jpg` | [pexels.com/photo/4663319](https://www.pexels.com/photo/4663319/) | cam | không | 2 |
| 53 | Chân váy kẻ cài cúc | `chan-vay-ke-cai-nut-goc-1.jpg` | [pexels.com/photo/1007019](https://www.pexels.com/photo/1007019/) | xam | không | 2 |
| 54 | Quần culottes ống rộng | `quan-au-culottes-goc-1.jpg` | [pexels.com/photo/885588](https://www.pexels.com/photo/885588/) | xanh-navy | không | 2 |
| 55 | Đầm midi tay dài | `vay-dam-midi-tay-dai-goc-1.jpg` | [pexels.com/photo/7109166](https://www.pexels.com/photo/7109166/) | do-do | không | 2 |
| 56 | Đầm hoa nhí tay lỡ | `vay-dam-hoa-nhi-goc-1.jpg` | [pexels.com/photo/8743580](https://www.pexels.com/photo/8743580/) | hong | không | 2 |
| 57 | Đầm chấm bi tay phồng | `vay-dam-cham-bi-tay-phong-goc-1.jpg` | [pexels.com/photo/10537227](https://www.pexels.com/photo/10537227/) | hong | không | 2 |
| 58 | Đầm maxi chấm bi | `vay-dam-maxi-cham-bi-goc-1.jpg` | [pexels.com/photo/8350517](https://www.pexels.com/photo/8350517/) | den | không | 2 |
| 59 | Đầm maxi tay dài | `vay-dam-maxi-tay-dai-goc-1.jpg` | [pexels.com/photo/9881568](https://www.pexels.com/photo/9881568/) | trang | không | 2 |
| 60 | Đầm linen thắt eo | `vay-dam-linen-tay-lo-goc-1.jpg` | [pexels.com/photo/2878784](https://www.pexels.com/photo/2878784/) | xanh-la | không | 2 |
| 61 | Đầm satin tay phồng | `vay-dam-satin-tay-phong-goc-1.jpg` | [pexels.com/photo/13776727](https://www.pexels.com/photo/13776727/) | xanh-ngoc | không | 2 |
| 62 | Túi tote canvas | `phu-kien-tui-tote-canvas-goc-1.jpg` | [pexels.com/photo/9869067](https://www.pexels.com/photo/9869067/) | kem | den | 2 |
| 63 | Túi canvas quai da | `phu-kien-tui-xach-canvas-da-goc-1.jpg` | [pexels.com/photo/35685402](https://www.pexels.com/photo/35685402/) | be | không | 1 |
| 63 | Túi canvas quai da | `phu-kien-tui-xach-canvas-da-goc-2.jpg` | [pexels.com/photo/35685415](https://www.pexels.com/photo/35685415/) | be | không | 1 |
| 64 | Khăn len đan móc | `phu-kien-khan-len-goc-1.jpg` | [pexels.com/photo/3605077](https://www.pexels.com/photo/3605077/) | nau | không | 2 |

Mã từ 25 trở đi là số thứ tự trong `doi_mau.py`. Trong database, sản phẩm được nhận ra bằng `slug`, trùng với tên ảnh.

## Ảnh banner trang chủ

| File | Link gốc |
|---|---|
| `static/images/banners/trang-chu-hero.jpg` | [pexels.com/photo/9968422](https://www.pexels.com/photo/9968422/) |
| `static/images/banners/trang-chu-bo-suu-tap.jpg` | [pexels.com/photo/298863](https://www.pexels.com/photo/298863/) |
