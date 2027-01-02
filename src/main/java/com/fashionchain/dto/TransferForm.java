package com.fashionchain.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class TransferForm {
    @NotNull(message = "Vui lòng chọn chi nhánh nguồn")
    private Long sourceBranchId;

    @NotNull(message = "Vui lòng chọn chi nhánh đích")
    private Long targetBranchId;

    @NotNull(message = "Vui lòng chọn sản phẩm/biến thể")
    private Long variantId;

    @Min(value = 1, message = "Số lượng tối thiểu là 1")
    private int quantity = 1;

    @Size(max = 500, message = "Ghi chú tối đa 500 ký tự")
    private String note;

    /** true = tạo ở trạng thái DRAFT; false = gửi duyệt ngay (PENDING). */
    private boolean draft = false;
}
