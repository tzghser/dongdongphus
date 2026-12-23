package com.example.controller;

import com.example.common.Result;
import com.example.exception.CustomException;
import com.example.utils.Checks;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.jdbc.BadSqlGrammarException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.UUID;
import java.util.regex.Pattern;

@RestController
@RequestMapping("/files")
public class FileController {
    private static final String INSERT_IMAGE = "INSERT INTO bookstore_image (file_name, image_data) VALUES (?, ?)";
    private static final Pattern UPLOADED_NAME = Pattern.compile(
            "[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}\\.(png|jpe?g|gif|webp)");
    private final JdbcTemplate jdbc;

    public FileController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @PostMapping("/upload")
    public Result upload(@RequestParam("file") MultipartFile file) {
        Checks.current();
        Checks.require(!file.isEmpty() && file.getSize() <= 5 * 1024 * 1024, "请选择不超过5MB的图片");
        String extension = extension(file.getOriginalFilename());
        Checks.require(imageType(extension) != null, "仅支持PNG、JPG、GIF、WebP图片");
        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException e) {
            throw new CustomException("500", "图片读取失败，请重试");
        }
        Checks.require(matchesImage(bytes, extension), "文件内容与图片类型不匹配");
        String fileName = UUID.randomUUID() + "." + extension;
        try {
            jdbc.update(INSERT_IMAGE, fileName, bytes);
        } catch (BadSqlGrammarException e) {
            if (!missingTable(e)) throw e;
            return Result.error("503", "远程数据库缺少图片表，请联系管理员");
        }
        return Result.success("/files/download/" + fileName);
    }

    @GetMapping("/download/{fileName}")
    public ResponseEntity<Resource> download(@PathVariable String fileName) {
        MediaType type = imageType(extension(fileName));
        if (type == null || fileName.contains("/") || fileName.contains("\\")
                || fileName.contains(":") || fileName.chars().anyMatch(Character::isISOControl)) {
            return ResponseEntity.notFound().build();
        }

        Resource resource = new ClassPathResource("bundled-images/" + fileName);
        if (resource.exists()) return ResponseEntity.ok().contentType(type).body(resource);
        if (!UPLOADED_NAME.matcher(fileName).matches()) return ResponseEntity.notFound().build();

        try {
            Resource uploaded = jdbc.query("SELECT image_data FROM bookstore_image WHERE file_name = ?",
                    rs -> rs.next() ? new ByteArrayResource(rs.getBytes(1)) : null, fileName);
            return uploaded == null ? ResponseEntity.notFound().build()
                    : ResponseEntity.ok().contentType(type).body(uploaded);
        } catch (BadSqlGrammarException e) {
            if (!missingTable(e)) throw e;
            return ResponseEntity.notFound().build();
        }
    }

    private static boolean missingTable(BadSqlGrammarException e) {
        return "42S02".equals(e.getSQLException().getSQLState());
    }

    private static String extension(String fileName) {
        if (fileName == null || !fileName.contains(".")) return "";
        return fileName.substring(fileName.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT);
    }

    private static MediaType imageType(String extension) {
        return switch (extension) {
            case "png" -> MediaType.IMAGE_PNG;
            case "jpg", "jpeg" -> MediaType.IMAGE_JPEG;
            case "gif" -> MediaType.IMAGE_GIF;
            case "webp" -> MediaType.valueOf("image/webp");
            default -> null;
        };
    }

    private static boolean matchesImage(byte[] bytes, String extension) {
        return switch (extension) {
            case "png" -> bytes.length >= 8 && bytes[0] == (byte) 137
                    && asciiAt(bytes, 1, "PNG\r\n\u001a\n");
            case "jpg", "jpeg" -> bytes.length >= 3 && bytes[0] == (byte) 255
                    && bytes[1] == (byte) 216 && bytes[2] == (byte) 255;
            case "gif" -> asciiAt(bytes, 0, "GIF87a") || asciiAt(bytes, 0, "GIF89a");
            case "webp" -> asciiAt(bytes, 0, "RIFF") && asciiAt(bytes, 8, "WEBP");
            default -> false;
        };
    }

    private static boolean asciiAt(byte[] bytes, int offset, String text) {
        return bytes.length >= offset + text.length()
                && new String(bytes, offset, text.length(), StandardCharsets.US_ASCII).equals(text);
    }
}
