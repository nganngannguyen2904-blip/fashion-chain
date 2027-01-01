package com.fashionchain.dto;

import com.fashionchain.entity.User;
import com.fashionchain.entity.enums.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class UserForm {
    @NotBlank(message = "Vui lòng nhập họ tên")
    @Size(max = 100, message = "Họ tên tối đa 100 ký tự")
    private String fullName;

    @NotBlank(message = "Vui lòng nhập email")
    @Email(message = "Email không hợp lệ")
    @Size(max = 100, message = "Email tối đa 100 ký tự")
    private String email;

    @Pattern(regexp = "^$|^0\\d{9,10}$", message = "Số điện thoại gồm 10-11 chữ số, bắt đầu bằng 0")
    private String phone;

    /** Bắt buộc khi tạo mới; để trống khi sửa để giữ nguyên mật khẩu cũ. */
    @Size(max = 100)
    private String password;

    @NotNull(message = "Vui lòng chọn vai trò")
    private Role role = Role.STAFF;

    private Long branchId;

    private boolean enabled = true;

    public static UserForm from(User u) {
        UserForm f = new UserForm();
        f.setFullName(u.getFullName());
        f.setEmail(u.getEmail());
        f.setPhone(u.getPhone());
        f.setRole(u.getRole());
        f.setBranchId(u.getBranch() == null ? null : u.getBranch().getId());
        f.setEnabled(u.isEnabled());
        return f;
    }
}
