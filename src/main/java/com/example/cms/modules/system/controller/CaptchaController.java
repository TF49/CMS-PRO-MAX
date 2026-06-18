package com.example.cms.modules.system.controller;

import com.example.cms.common.Result;
import com.example.cms.common.annotation.RateLimit;
import com.example.cms.common.annotation.RateLimit.LimitType;
import com.example.cms.common.util.CaptchaUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 验证码控制器
 * 处理验证码生成和验证请求
 */
@RestController
@RequestMapping("/api/captcha")
public class CaptchaController {

    @Autowired
    private CaptchaUtils captchaUtils;

    /**
     * 生成验证码
     *
     * @return 验证码key和Base64图片
     */
    @GetMapping("/generate")
    @RateLimit(key = "captcha_generate", period = 60, limit = 30, limitType = LimitType.IP)
    public Result<Object> generateCaptcha() {
        try {
            Map<String, String> captcha = captchaUtils.generateCaptcha();
            return Result.success(captcha);
        } catch (Exception e) {
            return Result.error("生成验证码失败");
        }
    }

    /**
     * 验证验证码
     *
     * @param body 验证码key和用户输入
     * @return 验证结果
     */
    @PostMapping("/verify")
    @RateLimit(key = "captcha_verify", period = 60, limit = 20, limitType = LimitType.IP)
    public Result<Object> verifyCaptcha(@RequestBody VerifyCaptchaBody body) {
        try {
            boolean valid = captchaUtils.verifyCaptcha(body.getKey(), body.getCode());
            if (valid) {
                return Result.success("验证码正确");
            } else {
                return Result.error("验证码错误或已过期");
            }
        } catch (Exception e) {
            return Result.error("验证验证码失败");
        }
    }
}

/**
 * 验证验证码请求体
 */
class VerifyCaptchaBody {
    private String key;
    private String code;

    public String getKey() {
        return key;
    }

    public void setKey(String key) {
        this.key = key;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }
}
