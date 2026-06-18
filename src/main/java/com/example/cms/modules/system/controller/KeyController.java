package com.example.cms.modules.system.controller;

import com.example.cms.common.Result;
import com.example.cms.common.annotation.RateLimit;
import com.example.cms.common.annotation.RateLimit.LimitType;
import com.example.cms.common.util.RSAUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

/**
 * 密钥控制器
 * 提供RSA公钥给前端用于密码加密
 */
@RestController
@RequestMapping("/api/key")
public class KeyController {

    @Autowired
    private RSAUtils rsaUtils;

    /**
     * 获取RSA公钥
     *
     * @return Base64编码的公钥
     */
    @GetMapping("/public")
    @RateLimit(key = "key_public", period = 60, limit = 30, limitType = LimitType.IP)
    public Result<Object> getPublicKey() {
        try {
            return Result.success(rsaUtils.getPublicKey());
        } catch (Exception e) {
            return Result.error("获取公钥失败");
        }
    }
}
