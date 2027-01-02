package com.fashionchain.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class ReviewForm {
    @NotNull(message = "Vui lòng chọn đơn hàng đã hoàn tất")
    private Long orderId;

    @Min(value = 1, message = "Đánh giá từ 1 đến 5 sao")
    @Max(value = 5, message = "Đánh giá từ 1 đến 5 sao")
    private int rating = 5;

    @Size(max = 2000, message = "Bình luận tối đa 2000 ký tự")
    private String comment;
}
