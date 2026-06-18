package com.example.cms.common.util;

import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;
import java.security.*;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;

import javax.crypto.Cipher;

/**
 * RSA非对称加密工具类
 * 系统启动时生成RSA密钥对，公钥提供给前端加密，私钥用于后端解密
 */
@Component
public class RSAUtils {

    /**
     * 密钥长度
     */
    private static final int KEY_SIZE = 2048;

    /**
     * 加密算法
     */
    private static final String ALGORITHM = "RSA";

    /**
     * 转换算法
     */
    private static final String TRANSFORMATION = "RSA/ECB/PKCS1Padding";

    /**
     * 公钥（Base64编码）
     */
    private String publicKeyBase64;

    /**
     * 私钥对象
     */
    private PrivateKey privateKey;

    /**
     * 初始化密钥对
     */
    @PostConstruct
    public void init() throws NoSuchAlgorithmException {
        KeyPairGenerator keyPairGenerator = KeyPairGenerator.getInstance(ALGORITHM);
        keyPairGenerator.initialize(KEY_SIZE);
        KeyPair keyPair = keyPairGenerator.generateKeyPair();

        PublicKey publicKey = keyPair.getPublic();
        privateKey = keyPair.getPrivate();

        publicKeyBase64 = Base64.getEncoder().encodeToString(publicKey.getEncoded());
    }

    /**
     * 获取公钥（Base64编码）
     *
     * @return Base64编码的公钥
     */
    public String getPublicKey() {
        return publicKeyBase64;
    }

    /**
     * 使用私钥解密
     *
     * @param encryptedData Base64编码的加密数据
     * @return 解密后的明文
     */
    public String decrypt(String encryptedData) {
        try {
            byte[] encryptedBytes = Base64.getDecoder().decode(encryptedData);
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.DECRYPT_MODE, privateKey);
            byte[] decryptedBytes = cipher.doFinal(encryptedBytes);
            return new String(decryptedBytes, "UTF-8");
        } catch (Exception e) {
            throw new RuntimeException("RSA解密失败", e);
        }
    }

    /**
     * 使用公钥加密（仅用于测试）
     *
     * @param data 明文数据
     * @param publicKeyBase64 Base64编码的公钥
     * @return Base64编码的加密数据
     */
    public static String encrypt(String data, String publicKeyBase64) {
        try {
            byte[] publicKeyBytes = Base64.getDecoder().decode(publicKeyBase64);
            KeyFactory keyFactory = KeyFactory.getInstance(ALGORITHM);
            X509EncodedKeySpec keySpec = new X509EncodedKeySpec(publicKeyBytes);
            PublicKey publicKey = keyFactory.generatePublic(keySpec);

            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.ENCRYPT_MODE, publicKey);
            byte[] encryptedBytes = cipher.doFinal(data.getBytes("UTF-8"));
            return Base64.getEncoder().encodeToString(encryptedBytes);
        } catch (Exception e) {
            throw new RuntimeException("RSA加密失败", e);
        }
    }

    /**
     * 获取密钥信息（用于调试）
     */
    public Map<String, String> getKeyInfo() {
        Map<String, String> info = new HashMap<>();
        info.put("publicKey", publicKeyBase64);
        info.put("keySize", String.valueOf(KEY_SIZE));
        return info;
    }
}
