package com.example.cms.modules.system.controller;

import com.example.cms.common.Result;
import com.example.cms.common.annotation.Idempotent;
import com.example.cms.common.annotation.RateLimit;
import com.example.cms.common.annotation.RateLimit.LimitType;
import com.example.cms.common.util.CaptchaUtils;
import com.example.cms.framework.web.BaseController;
import com.example.cms.modules.system.service.AuthResult;
import com.example.cms.modules.system.service.AuthService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import javax.validation.Valid;
import javax.validation.constraints.*;

/**
 * 用户认证控制器
 * 处理用户登录、注册等认证相关请求
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController extends BaseController {

    @Autowired
    private AuthService authService;
    
    @Autowired
    private com.example.cms.modules.system.service.UserService userService;
    
    @Autowired
    private CaptchaUtils captchaUtils;

    /**
     * 用户登录
     */
    @PostMapping("/login")
    @RateLimit(key = "login", period = 60, limit = 10)
    public Result<Object> login(@RequestBody @Valid LoginBody loginBody) {
        try {
            // 验证验证码
            if (!captchaUtils.verifyCaptcha(loginBody.getCaptchaKey(), loginBody.getCaptchaCode())) {
                return error("验证码错误或已过期");
            }
            
            // 调用认证服务进行登录验证
            AuthResult result = authService.login(loginBody.getUsername(), loginBody.getPassword());
            
            if (result.isSuccess()) {
                return success(new LoginResult(result.getToken(), result.getMessage(), result.getUser()));
            } else {
                return error(result.getMessage());
            }
        } catch (Exception e) {
            return error("登录失败，请稍后重试");
        }
    }

    /**
     * 用户注册
     */
    @PostMapping("/register")
    @RateLimit(key = "register", period = 3600, limit = 5)
    @Idempotent(message = "注册正在处理，请勿重复提交")
    public Result<Object> register(@RequestBody @Valid RegisterBody registerBody) {
        try {
            // 验证验证码
            if (!captchaUtils.verifyCaptcha(registerBody.getCaptchaKey(), registerBody.getCaptchaCode())) {
                return error("验证码错误或已过期");
            }
            
            // 检查密码确认
            if (!registerBody.getPassword().equals(registerBody.getConfirmPassword())) {
                return error("两次输入的密码不一致，请重新输入");
            }
            
            // 创建用户对象
            com.example.cms.modules.system.entity.User user = 
                new com.example.cms.modules.system.entity.User();
            user.setUsername(registerBody.getUsername());
            user.setPassword(registerBody.getPassword());
            user.setIdCard(registerBody.getIdCard());
            user.setRole(registerBody.getRole());
            user.setIsActive(true);
            
            // 先检查用户名是否已存在
            com.example.cms.modules.system.entity.User existingUser = userService.findByUsername(registerBody.getUsername());
            if (existingUser != null) {
                return error("该用户名已被注册，请选择其他用户名");
            }
            
            // 检查管理员唯一性
            if ("ADMIN".equals(registerBody.getRole())) {
                // 查找所有用户
                java.util.List<com.example.cms.modules.system.entity.User> allUsers = userService.findAll();
                // 检查是否已存在管理员
                for (com.example.cms.modules.system.entity.User u : allUsers) {
                    if ("ADMIN".equals(u.getRole())) {
                        return error("系统中已存在管理员账户，无法创建新的管理员");
                    }
                }
            }
            
            // 调用认证服务进行注册
            boolean success = authService.register(user);
            
            if (success) {
                return success("注册成功");
            } else {
                return error("注册失败，请稍后重试");
            }
        } catch (Exception e) {
            return error("注册失败，请稍后重试");
        }
    }

    /**
     * 验证用户名和身份证号，用于忘记密码
     */
    @PostMapping("/forgot-password")
    @RateLimit(key = "forgot_password", period = 300, limit = 5)
    public Result<Object> forgotPassword(@RequestBody @Valid ForgotPasswordBody forgotPasswordBody) {
        try {
            // 验证验证码
            if (!captchaUtils.verifyCaptcha(forgotPasswordBody.getCaptchaKey(), forgotPasswordBody.getCaptchaCode())) {
                return error("验证码错误或已过期");
            }
            
            // 调用认证服务验证用户名和身份证号
            boolean success = authService.verifyUserIdentity(forgotPasswordBody.getUsername(), forgotPasswordBody.getIdCard());
            
            if (success) {
                return success("身份验证成功");
            } else {
                return error("用户名或身份证号错误，请检查输入信息");
            }
        } catch (Exception e) {
            return error("身份验证失败，请稍后重试");
        }
    }

    /**
     * 验证重置密码Token
     */
    @PostMapping("/verify-reset-token")
    @RateLimit(key = "auth_verify_reset_token", period = 60, limit = 30, limitType = LimitType.IP)
    public Result<Object> verifyResetToken(@RequestBody @Valid VerifyResetTokenBody verifyResetTokenBody) {
        try {
            // 调用认证服务验证重置密码Token
            boolean isValid = authService.verifyResetToken(verifyResetTokenBody.getToken());
            
            if (isValid) {
                return success("Token有效");
            } else {
                return error("Token无效或已过期，请重新获取重置链接");
            }
        } catch (Exception e) {
            return error("验证Token失败，请稍后重试");
        }
    }

    /**
     * 重置密码
     */
    @PostMapping("/reset-password")
    @RateLimit(key = "reset_password", period = 300, limit = 5)
    public Result<Object> resetPassword(@RequestBody @Valid ResetPasswordBody resetPasswordBody) {
        try {
            // 验证验证码
            if (!captchaUtils.verifyCaptcha(resetPasswordBody.getCaptchaKey(), resetPasswordBody.getCaptchaCode())) {
                return error("验证码错误或已过期");
            }
            
            // 检查密码确认
            if (!resetPasswordBody.getNewPassword().equals(resetPasswordBody.getConfirmPassword())) {
                return error("两次输入的密码不一致，请重新输入");
            }
            
            boolean success;
            
            // 根据请求体中是否包含token选择不同的重置密码方式
            if (resetPasswordBody.getToken() != null && !resetPasswordBody.getToken().isEmpty()) {
                // 基于令牌重置密码
                success = authService.resetPassword(resetPasswordBody.getToken(), resetPasswordBody.getNewPassword());
                if (!success) {
                    return error("密码重置失败，Token无效或已过期，请重新获取重置链接");
                }
            } else {
                // 基于用户名和身份证号重置密码
                success = authService.resetPassword(resetPasswordBody.getUsername(), resetPasswordBody.getIdCard(), resetPasswordBody.getNewPassword());
                if (!success) {
                    return error("密码重置失败，用户名或身份证号错误，请检查输入信息");
                }
            }
            
            return success("密码重置成功");
        } catch (Exception e) {
            return error("重置密码失败，请稍后重试");
        }
    }

    /**
     * 验证Token
     */
    @PostMapping("/validate")
    @RateLimit(key = "auth_validate", period = 60, limit = 30, limitType = LimitType.IP)
    public Result<Object> validate(@RequestBody @Valid ValidateBody validateBody) {
        try {
            boolean isValid = authService.validateToken(validateBody.getToken());
            if (isValid) {
                return success("Token有效");
            } else {
                return error("Token无效");
            }
        } catch (Exception e) {
            return error("验证失败：" + e.getMessage());
        }
    }

    /**
     * 获取当前用户信息
     */
    @GetMapping("/current")
    @RateLimit(key = "auth_current_user", period = 60, limit = 60, limitType = LimitType.USER)
    public Result<Object> getCurrentUser(@RequestHeader("Authorization") String authHeader) {
        try {
            // 提取Token（去除"Bearer "前缀）
            String token = authHeader.startsWith("Bearer ") ? authHeader.substring(7) : authHeader;
            
            com.example.cms.modules.system.entity.User user = authService.getCurrentUser(token);
            if (user != null) {
                // 清除敏感信息
                user.setPassword(null);
                return success(user);
            } else {
                return error("Token无效或已过期");
            }
        } catch (Exception e) {
            return error("获取用户信息失败：" + e.getMessage());
        }
    }
}

/**
 * 登录请求体
 */
class LoginBody {
    @NotBlank(message = "用户名不能为空")
    private String username;
    @NotBlank(message = "密码不能为空")
    private String password;
    private String role;
    @NotBlank(message = "验证码key不能为空")
    private String captchaKey;
    @NotBlank(message = "验证码不能为空")
    private String captchaCode;

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public String getCaptchaKey() {
        return captchaKey;
    }

    public void setCaptchaKey(String captchaKey) {
        this.captchaKey = captchaKey;
    }

    public String getCaptchaCode() {
        return captchaCode;
    }

    public void setCaptchaCode(String captchaCode) {
        this.captchaCode = captchaCode;
    }
}

/**
 * 注册请求体
 */
class RegisterBody {
    @NotBlank(message = "用户名不能为空")
    @Size(min = 3, max = 20, message = "用户名长度必须在3-20个字符之间")
    private String username;
    @NotBlank(message = "密码不能为空")
    @Size(min = 6, max = 20, message = "密码长度必须在6-20个字符之间")
    private String password;
    @NotBlank(message = "确认密码不能为空")
    private String confirmPassword;
    @NotBlank(message = "身份证号不能为空")
    private String idCard;
    private String role;
    @NotBlank(message = "验证码key不能为空")
    private String captchaKey;
    @NotBlank(message = "验证码不能为空")
    private String captchaCode;

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getConfirmPassword() {
        return confirmPassword;
    }

    public void setConfirmPassword(String confirmPassword) {
        this.confirmPassword = confirmPassword;
    }

    public String getIdCard() {
        return idCard;
    }

    public void setIdCard(String idCard) {
        this.idCard = idCard;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public String getCaptchaKey() {
        return captchaKey;
    }

    public void setCaptchaKey(String captchaKey) {
        this.captchaKey = captchaKey;
    }

    public String getCaptchaCode() {
        return captchaCode;
    }

    public void setCaptchaCode(String captchaCode) {
        this.captchaCode = captchaCode;
    }
}

/**
 * 忘记密码请求体
 */
class ForgotPasswordBody {
    @NotBlank(message = "用户名不能为空")
    private String username;
    @NotBlank(message = "身份证号不能为空")
    private String idCard;
    @NotBlank(message = "验证码key不能为空")
    private String captchaKey;
    @NotBlank(message = "验证码不能为空")
    private String captchaCode;

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getIdCard() {
        return idCard;
    }

    public void setIdCard(String idCard) {
        this.idCard = idCard;
    }

    public String getCaptchaKey() {
        return captchaKey;
    }

    public void setCaptchaKey(String captchaKey) {
        this.captchaKey = captchaKey;
    }

    public String getCaptchaCode() {
        return captchaCode;
    }

    public void setCaptchaCode(String captchaCode) {
        this.captchaCode = captchaCode;
    }
}

/**
 * 验证重置密码Token请求体
 */
class VerifyResetTokenBody {
    @NotBlank(message = "Token不能为空")
    private String token;

    public String getToken() {
        return token;
    }

    public void setToken(String token) {
        this.token = token;
    }
}

/**
 * 重置密码请求体
 */
class ResetPasswordBody {
    private String username;
    private String idCard;
    private String token;
    @NotBlank(message = "新密码不能为空")
    @Size(min = 6, max = 20, message = "新密码长度必须在6-20个字符之间")
    private String newPassword;
    @NotBlank(message = "确认密码不能为空")
    private String confirmPassword;
    @NotBlank(message = "验证码key不能为空")
    private String captchaKey;
    @NotBlank(message = "验证码不能为空")
    private String captchaCode;

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getIdCard() {
        return idCard;
    }

    public void setIdCard(String idCard) {
        this.idCard = idCard;
    }

    public String getToken() {
        return token;
    }

    public void setToken(String token) {
        this.token = token;
    }

    public String getNewPassword() {
        return newPassword;
    }

    public void setNewPassword(String newPassword) {
        this.newPassword = newPassword;
    }

    public String getConfirmPassword() {
        return confirmPassword;
    }

    public void setConfirmPassword(String confirmPassword) {
        this.confirmPassword = confirmPassword;
    }

    public String getCaptchaKey() {
        return captchaKey;
    }

    public void setCaptchaKey(String captchaKey) {
        this.captchaKey = captchaKey;
    }

    public String getCaptchaCode() {
        return captchaCode;
    }

    public void setCaptchaCode(String captchaCode) {
        this.captchaCode = captchaCode;
    }
}

/**
 * Token验证请求体
 */
class ValidateBody {
    @NotBlank(message = "Token不能为空")
    private String token;

    public String getToken() {
        return token;
    }

    public void setToken(String token) {
        this.token = token;
    }
}

/**
 * 登录结果返回体
 */
class LoginResult {
    private String token;
    private String message;
    private com.example.cms.modules.system.entity.User user;

    public LoginResult(String token, String message, com.example.cms.modules.system.entity.User user) {
        this.token = token;
        this.message = message;
        this.user = user;
    }

    public String getToken() {
        return token;
    }

    public void setToken(String token) {
        this.token = token;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public com.example.cms.modules.system.entity.User getUser() {
        return user;
    }

    public void setUser(com.example.cms.modules.system.entity.User user) {
        this.user = user;
    }
}