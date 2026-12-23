package com.example.service;

import com.example.exception.CustomException;
import com.example.utils.Checks;
import org.springframework.stereotype.Service;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.security.SecureRandom;
import java.time.Clock;
import java.util.Base64;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

@Service
public class CaptchaService {
    private static final long TTL_MILLIS = 120_000;
    private static final int MAX_ENTRIES = 10_000;
    private final Map<String, Entry> entries = new HashMap<>();
    private final Clock clock;
    private final SecureRandom random;

    private record Entry(String code, String purpose, long expiresAt) {}
    public record Challenge(String captchaId, String image, int expiresIn) {}

    public CaptchaService() {
        this(Clock.systemUTC(), new SecureRandom());
    }

    CaptchaService(Clock clock, SecureRandom random) {
        this.clock = clock;
        this.random = random;
    }

    public synchronized Challenge create(String purpose, String previousId) {
        Checks.require("login".equals(purpose) || "register".equals(purpose), "验证码用途无效");
        long now = clock.millis();
        entries.entrySet().removeIf(e -> e.getValue().expiresAt() <= now);
        Entry previous = entries.get(previousId);
        if (previous != null && previous.purpose().equals(purpose)) {
            entries.remove(previousId);
        }
        Checks.require(entries.size() < MAX_ENTRIES, "验证码请求繁忙，请稍后重试");
        String code = String.format(Locale.ROOT, "%04d", random.nextInt(10_000));
        String image = render(code);
        String id = UUID.randomUUID().toString();
        entries.put(id, new Entry(code, purpose, now + TTL_MILLIS));
        return new Challenge(id, image, (int) (TTL_MILLIS / 1000));
    }

    // Every verification attempt consumes the challenge, including wrong answers.
    public synchronized void verify(String id, String code, String purpose) {
        Entry entry = id == null ? null : entries.remove(id);
        if (entry == null || entry.expiresAt() <= clock.millis()) {
            throw new CustomException("400", "图片验证码已失效，请刷新后重试");
        }
        Checks.require(entry.purpose().equals(purpose)
                && code != null && code.matches("[0-9]{4}") && entry.code().equals(code),
                "图片验证码错误，请输入新图片中的4位数字");
    }

    private String render(String code) {
        BufferedImage image = new BufferedImage(144, 48, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = image.createGraphics();
        try {
            graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            graphics.setColor(new Color(237, 245, 255));
            graphics.fillRect(0, 0, 144, 48);
            for (int i = 0; i < 8; i++) {
                graphics.setColor(new Color(150 + random.nextInt(80), 170 + random.nextInt(60), 210));
                graphics.drawLine(random.nextInt(144), random.nextInt(48), random.nextInt(144), random.nextInt(48));
            }
            graphics.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 32));
            for (int i = 0; i < code.length(); i++) {
                graphics.setColor(new Color(30 + random.nextInt(70), 50 + random.nextInt(70), 110 + random.nextInt(70)));
                double angle = (random.nextInt(25) - 12) * Math.PI / 180;
                int x = 12 + i * 32;
                graphics.rotate(angle, x + 10, 25);
                graphics.drawString(String.valueOf(code.charAt(i)), x, 35);
                graphics.rotate(-angle, x + 10, 25);
            }
            for (int i = 0; i < 50; i++) {
                graphics.setColor(new Color(140, 170, 205));
                graphics.fillRect(random.nextInt(144), random.nextInt(48), 1, 1);
            }
        } finally {
            graphics.dispose();
        }
        try (ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            ImageIO.write(image, "png", output);
            return "data:image/png;base64," + Base64.getEncoder().encodeToString(output.toByteArray());
        } catch (IOException e) {
            throw new CustomException("500", "验证码图片生成失败，请重试");
        }
    }
}
