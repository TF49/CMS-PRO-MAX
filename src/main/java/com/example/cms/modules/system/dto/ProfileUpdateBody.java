package com.example.cms.modules.system.dto;

import lombok.Data;
import javax.validation.constraints.*;

/**
 * 用户自助更新资料请求体
 */
@Data
public class ProfileUpdateBody {
    @NotBlank(message = "用户名不能为空")
    @Size(min = 3, max = 20, message = "用户名长度必须在3-20个字符之间")
    private String username;

    @Pattern(regexp = "^1[3-9]\\d{9}$", message = "请输入正确的手机号")
    private String phone;

    @Email(message = "请输入正确的邮箱地址")
    private String email;
}