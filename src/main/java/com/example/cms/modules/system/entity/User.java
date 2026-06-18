package com.example.cms.modules.system.entity;

import lombok.Data;

import javax.validation.constraints.Email;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Pattern;
import java.time.LocalDateTime;

/**
 * 用户实体类
 * 用于系统认证和用户管理
 */
@Data
public class User {
    private Long id;
    @NotBlank(message = "用户名不能为空")
    private String username;
    @NotBlank(message = "密码不能为空")
    private String password;
    @Email(message = "请输入正确的邮箱地址")
    private String email;
    private String role;
    @Pattern(regexp = "^1[3-9]\\d{9}$", message = "请输入正确的手机号")
    private String phone;
    private String idCard;
    private Long householdId; // 关联的户籍ID
    private LocalDateTime createTime;
    private LocalDateTime lastLoginTime;
    private Boolean isActive;
}