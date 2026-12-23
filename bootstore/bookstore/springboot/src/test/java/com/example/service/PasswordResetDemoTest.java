package com.example.service;

import com.example.entity.User;
import com.example.exception.CustomException;
import com.example.mapper.UserMapper;
import com.example.utils.Passwords;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Clock;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PasswordResetDemoTest {
    private PasswordResetService service;
    private UserMapper users;
    private Clock clock;

    @BeforeEach
    void setup() {
        service = new PasswordResetService();
        users = mock(UserMapper.class);
        clock = mock(Clock.class);
        when(clock.millis()).thenReturn(1000L);
        ReflectionTestUtils.setField(service, "users", users);
        ReflectionTestUtils.setField(service, "demo", true);
        ReflectionTestUtils.setField(service, "clock", clock);
        User user = new User();
        user.setId(1);
        user.setEmail("test@example.com");
        when(users.selectByUsername("test")).thenReturn(user);
    }

    @Test
    void demoRequiresNoSmtpAndResetsPasswordWithFixedCode() {
        try (var mail = mockConstruction(JavaMailSenderImpl.class)) {
            var result = service.send("test", "test@example.com");
            assertTrue(result.simulated());
            assertEquals("123456", result.demoCode());
            assertTrue(mail.constructed().isEmpty());
            assertThrows(CustomException.class, () -> service.send("test", "test@example.com"));
            assertThrows(CustomException.class, () -> service.reset("test", "test@example.com", "000000", "newpass123"));
            service.reset("test", "test@example.com", "123456", "newpass123");
            var saved = ArgumentCaptor.forClass(User.class);
            verify(users).updateById(saved.capture());
            assertEquals(1, saved.getValue().getId());
            assertTrue(Passwords.matches("newpass123", saved.getValue().getPassword()));
            assertThrows(CustomException.class, () -> service.reset("test", "test@example.com", "123456", "newpass123"));
        }
    }

    @Test
    void fixedCodeRequiresRequestAndMatchingBoundEmail() {
        assertThrows(CustomException.class, () -> service.reset("test", "test@example.com", "123456", "newpass123"));
        assertThrows(CustomException.class, () -> service.send("test", "other@example.com"));
        verify(users, never()).updateById(any());
    }

    @Test
    void demoCodeExpiresAndCanBeRequestedAgain() {
        service.send("test", "test@example.com");
        when(clock.millis()).thenReturn(301001L);
        assertThrows(CustomException.class, () -> service.reset("test", "test@example.com", "123456", "newpass123"));
        assertEquals("123456", service.send("test", "test@example.com").demoCode());
    }

    @Test
    void tooManyWrongAttemptsBlockFixedCode() {
        service.send("test", "test@example.com");
        for (int i = 0; i < 5; i++) {
            assertThrows(CustomException.class, () -> service.reset("test", "test@example.com", "000000", "newpass123"));
        }
        assertThrows(CustomException.class, () -> service.reset("test", "test@example.com", "123456", "newpass123"));
        verify(users, never()).updateById(any());
    }
}
