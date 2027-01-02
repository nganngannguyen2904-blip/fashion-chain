package com.fashionchain.dto;

import com.fashionchain.entity.StoreBranch;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class BranchForm {
    @Size(max = 32, message = "Mã chi nhánh tối đa 32 ký tự")
    private String branchCode;

    @NotBlank(message = "Vui lòng nhập tên chi nhánh")
    @Size(max = 100, message = "Tên tối đa 100 ký tự")
    private String name;

    private Long regionId;

    @NotBlank(message = "Vui lòng nhập địa chỉ")
    @Size(max = 255, message = "Địa chỉ tối đa 255 ký tự")
    private String address;

    @Size(max = 100)
    private String city;

    @Size(max = 100)
    private String ward;

    @Pattern(regexp = "^$|^0\\d{9,10}$", message = "Số điện thoại gồm 10-11 chữ số, bắt đầu bằng 0")
    private String phone;

    @Email(message = "Email không hợp lệ")
    @Size(max = 100, message = "Email tối đa 100 ký tự")
    private String email;

    @Size(max = 100, message = "Tên quản lý tối đa 100 ký tự")
    private String managerName;

    @Size(max = 100, message = "Giờ mở cửa tối đa 100 ký tự")
    private String openingHours;

    @Size(max = 500)
    private String imageUrl;

    private boolean demoLocation = true;

    public static BranchForm from(StoreBranch b) {
        BranchForm f = new BranchForm();
        f.setBranchCode(b.getBranchCode());
        f.setName(b.getName());
        f.setRegionId(b.getRegion() != null ? b.getRegion().getId() : null);
        f.setAddress(b.getAddress());
        f.setCity(b.getCity());
        f.setWard(b.getWard());
        f.setPhone(b.getPhone());
        f.setEmail(b.getEmail());
        f.setManagerName(b.getManagerName());
        f.setOpeningHours(b.getOpeningHours());
        f.setImageUrl(b.getImageUrl());
        f.setDemoLocation(b.isDemoLocation());
        return f;
    }
}
