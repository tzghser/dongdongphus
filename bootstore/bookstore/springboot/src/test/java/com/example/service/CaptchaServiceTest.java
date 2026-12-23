package com.example.service;

import com.example.controller.WebController;
import com.example.entity.Account;
import com.example.entity.User;
import com.example.exception.CustomException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import javax.imageio.ImageIO;
import java.io.ByteArrayInputStream;
import java.security.SecureRandom;
import java.time.Clock;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CaptchaServiceTest {
    private CaptchaService service;
    private Clock clock;

    @BeforeEach
    void setup() {
        clock = mock(Clock.class);
        when(clock.millis()).thenReturn(1000L);
        SecureRandom random = mock(SecureRandom.class);
        when(random.nextInt(anyInt())).thenAnswer(invocation ->
                (int) invocation.getArgument(0) == 10_000 ? 123 : 0);
        service = new CaptchaService(clock, random);
    }

    @Test
    void returnsPngWithoutPlainTextAnswer() throws Exception {
        var challenge = service.create("login", null);
        var image = ImageIO.read(new ByteArrayInputStream(Base64.getDecoder()
                .decode(challenge.image().substring("data:image/png;base64,".length()))));
        assertEquals(144, image.getWidth());
        assertEquals(48, image.getHeight());
        assertEquals(120, challenge.expiresIn());
        var json = new ObjectMapper().readTree(new ObjectMapper().writeValueAsString(challenge));
        assertFalse(json.has("code"));
        assertFalse(json.has("answer"));
    }

    @Test
    void correctCodePreservesLeadingZeroAndIsSingleUse() {
        var c = service.create("login", null);
        assertDoesNotThrow(() -> service.verify(c.captchaId(), "0123", "login"));
        assertThrows(CustomException.class, () -> service.verify(c.captchaId(), "0123", "login"));
    }

    @Test
    void wrongAttemptConsumesCode() {
        var c = service.create("register", null);
        assertThrows(CustomException.class, () -> service.verify(c.captchaId(), "9999", "register"));
        assertThrows(CustomException.class, () -> service.verify(c.captchaId(), "0123", "register"));
    }

    @Test
    void expiredCodeCannotBeUsed() {
        var c = service.create("login", null);
        when(clock.millis()).thenReturn(121000L);
        assertThrows(CustomException.class, () -> service.verify(c.captchaId(), "0123", "login"));
    }

    @Test
    void refreshInvalidatesOldImage() {
        var old = service.create("login", null);
        var next = service.create("login", old.captchaId());
        assertNotEquals(old.captchaId(), next.captchaId());
        assertThrows(CustomException.class, () -> service.verify(old.captchaId(), "0123", "login"));
        assertDoesNotThrow(() -> service.verify(next.captchaId(), "0123", "login"));
    }

    @Test
    void cannotUseLoginCodeToRegister() {
        var c = service.create("login", null);
        assertThrows(CustomException.class, () -> service.verify(c.captchaId(), "0123", "register"));
    }

    @Test
    void rejectsMissingAndMalformedInput() {
        assertThrows(CustomException.class, () -> service.verify(null, null, "login"));
        var c = service.create("login", null);
        assertThrows(CustomException.class, () -> service.verify(c.captchaId(), "123", "login"));
        assertThrows(CustomException.class, () -> service.create("other", null));
    }

    @Test
    void loginCannotBypassCaptchaToQueryAccount() {
        WebController controller = new WebController();
        AdminService admins = mock(AdminService.class);
        ReflectionTestUtils.setField(controller, "captchaService", service);
        ReflectionTestUtils.setField(controller, "adminService", admins);
        Account account = new Account();
        account.setRole("ADMIN");
        assertThrows(CustomException.class, () -> controller.login(account));
        verifyNoInteractions(admins);
    }

    @Test
    void registrationRequiresAndConsumesValidCaptcha() {
        WebController controller = new WebController();
        UserService users = mock(UserService.class);
        ReflectionTestUtils.setField(controller, "captchaService", service);
        ReflectionTestUtils.setField(controller, "userService", users);
        User user = new User();
        assertThrows(CustomException.class, () -> controller.register(user));
        verifyNoInteractions(users);
        var c = service.create("register", null);
        user.setCaptchaId(c.captchaId());
        user.setCaptchaCode("0123");
        assertDoesNotThrow(() -> controller.register(user));
        assertThrows(CustomException.class, () -> controller.register(user));
        verify(users, times(1)).add(user);
    }
}
