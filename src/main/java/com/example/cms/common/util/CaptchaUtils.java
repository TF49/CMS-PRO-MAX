package com.example.cms.common.util;

import org.springframework.stereotype.Component;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.util.Base64;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * 验证码工具类
 * 生成图形验证码并存储，支持验证码验证和过期清理
 */
@Component
public class CaptchaUtils {

    /**
     * 验证码存储：key -> (验证码文本, 创建时间)
     */
    private final ConcurrentHashMap<String, CaptchaData> captchaStore = new ConcurrentHashMap<>();

    /**
     * 验证码有效期（分钟）
     */
    private static final long CAPTCHA_EXPIRE_MINUTES = 5;

    /**
     * 验证码宽度
     */
    private static final int WIDTH = 120;

    /**
     * 验证码高度
     */
    private static final int HEIGHT = 40;

    /**
     * 验证码字符数
     */
    private static final int CODE_LENGTH = 4;

    /**
     * 验证码字符集（排除易混淆字符）
     */
    private static final String CHARS = "23456789ABCDEFGHJKLMNPQRSTUVWXYZ";

    private final Random random = new Random();

    /**
     * 定时清理过期验证码
     */
    public CaptchaUtils() {
        ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(1);
        scheduler.scheduleAtFixedRate(this::cleanExpiredCaptchas, 1, 1, TimeUnit.MINUTES);
    }

    /**
     * 生成验证码
     *
     * @return 返回验证码key和Base64图片
     */
    public Map<String, String> generateCaptcha() {
        // 生成随机验证码文本
        String code = generateRandomCode();

        // 生成唯一key
        String key = generateKey();

        // 生成验证码图片
        String base64Image = generateCaptchaImage(code);

        // 存储验证码
        captchaStore.put(key, new CaptchaData(code, System.currentTimeMillis()));

        // 返回结果
        return Map.of(
                "key", key,
                "image", base64Image
        );
    }

    /**
     * 验证验证码
     *
     * @param key  验证码key
     * @param code 用户输入的验证码
     * @return 验证结果
     */
    public boolean verifyCaptcha(String key, String code) {
        if (key == null || code == null) {
            return false;
        }

        CaptchaData data = captchaStore.remove(key);
        if (data == null) {
            return false;
        }

        // 检查是否过期
        long elapsed = System.currentTimeMillis() - data.getCreateTime();
        if (elapsed > CAPTCHA_EXPIRE_MINUTES * 60 * 1000) {
            return false;
        }

        // 验证（忽略大小写）
        return data.getCode().equalsIgnoreCase(code.trim());
    }

    /**
     * 生成随机验证码文本
     */
    private String generateRandomCode() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < CODE_LENGTH; i++) {
            sb.append(CHARS.charAt(random.nextInt(CHARS.length())));
        }
        return sb.toString();
    }

    /**
     * 生成唯一key
     */
    private String generateKey() {
        return java.util.UUID.randomUUID().toString().replace("-", "");
    }

    /**
     * 生成验证码图片（Base64格式）
     */
    private String generateCaptchaImage(String code) {
        BufferedImage image = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2d = image.createGraphics();

        try {
            // 填充背景
            g2d.setColor(Color.WHITE);
            g2d.fillRect(0, 0, WIDTH, HEIGHT);

            // 绘制干扰线
            g2d.setStroke(new BasicStroke(1.0f));
            for (int i = 0; i < 8; i++) {
                g2d.setColor(randomColor(150, 220));
                int x1 = random.nextInt(WIDTH);
                int y1 = random.nextInt(HEIGHT);
                int x2 = random.nextInt(WIDTH);
                int y2 = random.nextInt(HEIGHT);
                g2d.drawLine(x1, y1, x2, y2);
            }

            // 绘制验证码字符
            g2d.setFont(new Font("Arial", Font.BOLD, 28));
            int x = 15;
            for (int i = 0; i < code.length(); i++) {
                g2d.setColor(randomColor(50, 150));
                g2d.drawString(String.valueOf(code.charAt(i)), x, 30);
                x += 25;
            }

            // 绘制干扰点
            for (int i = 0; i < 30; i++) {
                g2d.setColor(randomColor(100, 200));
                int px = random.nextInt(WIDTH);
                int py = random.nextInt(HEIGHT);
                g2d.fillRect(px, py, 2, 2);
            }

            // 转换为Base64
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            ImageIO.write(image, "png", baos);
            byte[] bytes = baos.toByteArray();
            return "data:image/png;base64," + Base64.getEncoder().encodeToString(bytes);
        } catch (Exception e) {
            throw new RuntimeException("生成验证码图片失败", e);
        } finally {
            g2d.dispose();
        }
    }

    /**
     * 生成随机颜色
     */
    private Color randomColor(int min, int max) {
        int r = min + random.nextInt(max - min);
        int g = min + random.nextInt(max - min);
        int b = min + random.nextInt(max - min);
        return new Color(r, g, b);
    }

    /**
     * 清理过期验证码
     */
    private void cleanExpiredCaptchas() {
        long now = System.currentTimeMillis();
        long expireTime = CAPTCHA_EXPIRE_MINUTES * 60 * 1000;

        captchaStore.entrySet().removeIf(entry ->
                (now - entry.getValue().getCreateTime()) > expireTime
        );
    }

    /**
     * 验证码数据类
     */
    private static class CaptchaData {
        private final String code;
        private final long createTime;

        public CaptchaData(String code, long createTime) {
            this.code = code;
            this.createTime = createTime;
        }

        public String getCode() {
            return code;
        }

        public long getCreateTime() {
            return createTime;
        }
    }
}
