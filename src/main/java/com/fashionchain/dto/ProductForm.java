package com.fashionchain.dto;

import com.fashionchain.entity.Product;
import com.fashionchain.entity.enums.ProductGender;
import com.fashionchain.entity.enums.ProductStyle;
import com.fashionchain.entity.enums.SizeGuideType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class ProductForm {
    @NotBlank(message = "Vui lòng nhập tên sản phẩm")
    @Size(max = 200, message = "Tên tối đa 200 ký tự")
    private String name;

    @NotNull(message = "Vui lòng chọn danh mục")
    private Long categoryId;

    @NotNull(message = "Vui lòng nhập giá")
    @DecimalMin(value = "0", message = "Giá không được âm")
    @Digits(integer = 12, fraction = 0, message = "Giá là số nguyên (VND)")
    private BigDecimal price;

    @DecimalMin(value = "0", message = "Giá gốc không được âm")
    @Digits(integer = 12, fraction = 0, message = "Giá gốc là số nguyên (VND)")
    private BigDecimal originalPrice;

    @Size(max = 200, message = "Chất liệu tối đa 200 ký tự")
    private String material;

    private SizeGuideType sizeGuideType = SizeGuideType.TOP;

    @NotNull(message = "Vui lòng chọn phong cách")
    private ProductStyle style = ProductStyle.BASIC;

    @NotNull(message = "Vui lòng chọn giới tính")
    private ProductGender gender = ProductGender.UNISEX;

    private boolean featured = false;

    @Size(max = 2000, message = "Mô tả tối đa 2000 ký tự")
    private String description;

    private boolean active = true;

    /** Danh sách màu cách nhau bởi dấu phẩy. Khi sửa: chỉ thêm tổ hợp màu x size mới. */
    @Size(max = 300)
    private String colors;

    @Size(max = 100)
    private String sizes;

    public static ProductForm from(Product p) {
        ProductForm f = new ProductForm();
        f.setName(p.getName());
        f.setCategoryId(p.getCategory().getId());
        f.setPrice(p.getPrice());
        f.setOriginalPrice(p.getOriginalPrice());
        f.setMaterial(p.getMaterial());
        f.setSizeGuideType(p.getSizeGuideType() != null ? p.getSizeGuideType() : SizeGuideType.TOP);
        f.setStyle(p.getStyle());
        f.setGender(p.getGender() != null ? p.getGender() : ProductGender.UNISEX);
        f.setFeatured(p.isFeatured());
        f.setDescription(p.getDescription());
        f.setActive(p.isActive());
        return f;
    }
}
