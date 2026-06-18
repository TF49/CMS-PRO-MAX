package com.example.cms.modules.system.controller;

import com.example.cms.common.Result;
import com.example.cms.common.annotation.RateLimit;
import com.example.cms.common.annotation.RateLimit.LimitType;
import com.example.cms.common.annotation.RequiresRole;
import com.example.cms.common.annotation.Idempotent;
import com.example.cms.common.util.UserContext;
import com.example.cms.modules.system.dto.ChangePasswordBody;
import com.example.cms.modules.system.dto.ProfileUpdateBody;
import com.example.cms.modules.system.entity.User;
import com.example.cms.modules.system.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import javax.validation.Valid;

import java.util.List;
import java.util.regex.Pattern;

/**
 * 用户管理Controller
 * 处理用户相关的请求
 */
@RestController
@RequestMapping("/api/user")
public class UserController {

    private static final Pattern PHONE_PATTERN = Pattern.compile("^1[3-9]\\d{9}$");
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");
    
    @Autowired
    private UserService userService;

    /**
     * 当前用户更新个人资料
     */
    @PutMapping("/profile")
    @RequiresRole({"USER"})
    @RateLimit(key = "user_profile", period = 60, limit = 30, limitType = LimitType.USER)
    public Result<Object> updateProfile(@RequestBody @Valid ProfileUpdateBody body) {
        try {
            Long currentUserId = UserContext.getCurrentUserId();
            if (currentUserId == null) {
                return Result.error("用户未登录");
            }

            User existingUser = userService.findById(currentUserId);
            if (existingUser == null) {
                return Result.error("用户不存在");
            }

            String username = body.getUsername() != null ? body.getUsername().trim() : "";
            String phone = body.getPhone() != null ? body.getPhone().trim() : "";
            String email = body.getEmail() != null ? body.getEmail().trim() : "";

            if (!username.equals(existingUser.getUsername())) {
                User duplicateUser = userService.findByUsername(username);
                if (duplicateUser != null && !duplicateUser.getId().equals(currentUserId)) {
                    return Result.error("该用户名已被使用");
                }
            }

            if (!email.isEmpty()) {
                User duplicateEmailUser = userService.findByEmail(email);
                if (duplicateEmailUser != null && !duplicateEmailUser.getId().equals(currentUserId)) {
                    return Result.error("该邮箱已被使用");
                }
            }

            int result = userService.updateProfile(
                    currentUserId,
                    username,
                    phone.isEmpty() ? null : phone,
                    email.isEmpty() ? null : email
            );

            if (result > 0) {
                User updatedUser = userService.findById(currentUserId);
                if (updatedUser != null) {
                    updatedUser.setPassword(null);
                }
                return Result.success(updatedUser);
            }
            return Result.error("资料保存失败");
        } catch (Exception e) {
            return Result.error("更新资料时发生错误：" + e.getMessage());
        }
    }

    /**
     * 当前用户修改密码
     */
    @PutMapping("/changePassword")
    @RequiresRole({"USER"})
    @RateLimit(key = "user_changepwd", period = 60, limit = 10, limitType = LimitType.IP)
    public Result<Object> changePassword(@RequestBody @Valid ChangePasswordBody body) {
        try {
            Long currentUserId = UserContext.getCurrentUserId();
            if (currentUserId == null) {
                return Result.error("用户未登录");
            }

            String oldPassword = body.getOldPassword().trim();
            String newPassword = body.getNewPassword().trim();

            if (oldPassword.equals(newPassword)) {
                return Result.error("新密码不能与当前密码相同");
            }

            int result = userService.changePassword(currentUserId, oldPassword, newPassword);
            if (result == -1) {
                return Result.error("当前密码错误");
            }
            if (result > 0) {
                return Result.success("密码修改成功");
            }
            return Result.error("密码修改失败");
        } catch (Exception e) {
            return Result.error("修改密码时发生错误：" + e.getMessage());
        }
    }
    
    /**
     * 更新用户信息
     */
    @PutMapping("/update")
    @RequiresRole({"ADMIN"})
    @RateLimit(key = "user_update", period = 60, limit = 30, limitType = LimitType.IP)
    public Result<Object> updateUser(@RequestBody @Valid User user) {
        try {
            if (user.getId() == null) {
                return Result.error("用户ID不能为空");
            }
            
            // 检查用户是否存在
            User existingUser = userService.findById(user.getId());
            if (existingUser == null) {
                return Result.error("用户不存在");
            }
            
            // 更新用户信息
            int result = userService.update(user);
            
            if (result > 0) {
                return Result.success(null);
            } else {
                return Result.error("用户信息更新失败");
            }
        } catch (Exception e) {
            return Result.error("更新用户信息时发生错误：" + e.getMessage());
        }
    }
    
    /**
     * 根据ID获取用户信息
     */
    @GetMapping("/info/{id}")
    @RequiresRole({"ADMIN"})
    @RateLimit(key = "user_info", period = 60, limit = 30, limitType = LimitType.USER)
    public Result<User> getUserInfo(@PathVariable Long id) {
        try {
            User user = userService.findById(id);
            if (user != null) {
                user.setPassword(null); // 隐藏密码
                return Result.success(user);
            } else {
                return Result.error("用户不存在");
            }
        } catch (Exception e) {
            return Result.error("获取用户信息时发生错误：" + e.getMessage());
        }
    }
    
    /**
     * 获取所有用户信息，支持搜索和分页
     */
    @GetMapping("/list")
    @RequiresRole({"ADMIN"})
    @RateLimit(key = "user_list", period = 60, limit = 60, limitType = LimitType.USER)
    public Result<Object> getAllUsers(
            @RequestParam(required = false) String username,
            @RequestParam(required = false) String idCard,
            @RequestParam(required = false) Boolean isActive,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        try {
            // 验证分页参数
            if (page < 1) {
                page = 1;
            }
            if (size < 1 || size > 100) {
                size = 10;
            }
            
            // 将空字符串转换为null，便于后端查询
            if (username != null && username.trim().isEmpty()) {
                username = null;
            }
            if (idCard != null && idCard.trim().isEmpty()) {
                idCard = null;
            }
            
            // 调用搜索方法
            List<User> users = userService.findByUsernameOrIdCard(username, idCard, isActive, page, size);
            // 统计符合条件的用户总数
            int total = userService.countByUsernameOrIdCard(username, idCard, isActive);
            
            // 隐藏所有用户的密码
            users.forEach(user -> user.setPassword(null));
            
            // 构造分页响应
            java.util.Map<String, Object> result = new java.util.HashMap<>();
            result.put("data", users);
            result.put("total", total);
            result.put("page", page);
            result.put("size", size);
            result.put("pages", (total + size - 1) / size);
            
            return Result.success(result);
        } catch (Exception e) {
            return Result.error("获取用户列表时发生错误：" + e.getMessage());
        }
    }
    
    /**
     * 添加用户
     */
    @PostMapping("/add")
    @RequiresRole({"ADMIN"})
    @RateLimit(key = "user_add", period = 60, limit = 20, limitType = LimitType.IP)
    @Idempotent(message = "添加用户请求正在处理，请勿重复提交")
    public Result<Object> addUser(@RequestBody @Valid User user) {
        try {
            if (user.getUsername() == null || user.getPassword() == null) {
                return Result.error("用户名和密码不能为空");
            }
            
            // 检查用户名是否已存在
            User existingUser = userService.findByUsername(user.getUsername());
            if (existingUser != null) {
                return Result.error("用户名已存在");
            }
            
            // 检查邮箱是否已存在
            if (user.getEmail() != null) {
                User existingEmailUser = userService.findByEmail(user.getEmail());
                if (existingEmailUser != null) {
                    return Result.error("邮箱已存在");
                }
            }
            
            // 添加用户
            int result = userService.register(user);
            
            if (result > 0) {
                return Result.success(null);
            } else {
                return Result.error("添加用户失败");
            }
        } catch (Exception e) {
            return Result.error("添加用户时发生错误：" + e.getMessage());
        }
    }
    
    /**
     * 删除用户
     */
    @DeleteMapping("/{id}")
    @RequiresRole({"ADMIN"})
    @RateLimit(key = "user_delete", period = 60, limit = 20, limitType = LimitType.IP)
    public Result<Object> deleteUser(@PathVariable Long id) {
        try {
            // 检查用户是否存在
            User existingUser = userService.findById(id);
            if (existingUser == null) {
                return Result.error("用户不存在");
            }
            
            // 删除用户
            int result = userService.deleteById(id);
            
            if (result > 0) {
                return Result.success(null);
            } else {
                return Result.error("删除用户失败");
            }
        } catch (Exception e) {
            return Result.error("删除用户时发生错误：" + e.getMessage());
        }
    }
}