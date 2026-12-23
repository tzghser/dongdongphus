package com.example.service;

import com.example.controller.FileController;
import com.example.entity.User;
import com.example.utils.TokenUtils;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.MediaType;
import org.springframework.jdbc.BadSqlGrammarException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.ResultSetExtractor;
import org.springframework.mock.web.MockMultipartFile;

import java.sql.SQLException;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ImageStorageTest {
    @Test
    void bundledImageDoesNotNeedDatabaseOrWorkingDirectory() throws Exception {
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        var response = new FileController(jdbc).download("1756391479180-63839090.jpg");
        assertEquals(200, response.getStatusCode().value());
        assertEquals(MediaType.IMAGE_JPEG, response.getHeaders().getContentType());
        try (var image = response.getBody().getInputStream()) {
            assertEquals(255, image.read());
            assertEquals(216, image.read());
        }
        verifyNoInteractions(jdbc);
    }

    @Test
    void uploadedBytesAreStoredInTheExistingImageTable() {
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        byte[] image = {(byte) 255, (byte) 216, (byte) 255};
        var savedName = new AtomicReference<String>();
        when(jdbc.update(startsWith("INSERT INTO bookstore_image"), anyString(), any(byte[].class)))
                .thenAnswer(call -> {
                    savedName.set(call.getArgument(1));
                    assertArrayEquals(image, call.getArgument(2));
                    return 1;
                });
        try (var tokens = mockStatic(TokenUtils.class)) {
            tokens.when(TokenUtils::getCurrentUser).thenReturn(new User());
            var upload = new FileController(jdbc).upload(new MockMultipartFile("file", "cover.jpg", "image/jpeg", image));
            assertEquals("/files/download/" + savedName.get(), upload.getData());
        }
        when(jdbc.query(startsWith("SELECT image_data"), any(ResultSetExtractor.class), eq(savedName.get())))
                .thenReturn(new ByteArrayResource(image));
        var response = new FileController(jdbc).download(savedName.get());
        assertEquals(200, response.getStatusCode().value());
        assertArrayEquals(image, ((ByteArrayResource) response.getBody()).getByteArray());
        verify(jdbc, never()).execute(anyString());
    }

    @Test
    void missingImageTableReturnsAnErrorWithoutCreatingATable() {
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        when(jdbc.update(startsWith("INSERT INTO bookstore_image"), anyString(), any(byte[].class)))
                .thenThrow(new BadSqlGrammarException("insert", "INSERT", new SQLException("missing table", "42S02")));
        byte[] image = {(byte) 255, (byte) 216, (byte) 255};
        try (var tokens = mockStatic(TokenUtils.class)) {
            tokens.when(TokenUtils::getCurrentUser).thenReturn(new User());
            var result = new FileController(jdbc).upload(new MockMultipartFile("file", "cover.jpg", "image/jpeg", image));
            assertEquals("503", result.getCode());
            assertTrue(result.getMsg().contains("缺少图片表"));
        }
        verify(jdbc, never()).execute(anyString());
    }

    @Test
    void rejectsTraversalAndUnknownBundledFile() {
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        var files = new FileController(jdbc);
        assertEquals(404, files.download("../other.jpg").getStatusCode().value());
        assertEquals(404, files.download("missing.jpg").getStatusCode().value());
        verifyNoInteractions(jdbc);
    }
}
