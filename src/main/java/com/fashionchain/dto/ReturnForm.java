package com.fashionchain.dto;

import com.fashionchain.entity.enums.ReturnType;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class ReturnForm {
    @NotNull(message = "Vui lòng chọn sản phẩm cần đổi trả")
    private Long orderItemId;

    @Min(value = 1, message = "Số lượng tối thiểu là 1")
    private int quantity = 1;

    @NotNull
    private ReturnType type = ReturnType.RETURN;

    @NotBlank(message = "Vui lòng chọn lý do đổi trả")
    @Size(max = 100)
    private String reason;

    @Size(max = 1000, message = "Mô tả tối đa 1000 ký tự")
    private String description;
}
