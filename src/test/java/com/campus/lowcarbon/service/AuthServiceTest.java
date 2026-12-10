package com.campus.lowcarbon.service;

import com.campus.lowcarbon.TestSupport;
import com.campus.lowcarbon.app.AppContext;
import com.campus.lowcarbon.exception.AuthException;
import com.campus.lowcarbon.exception.ValidationException;
import com.campus.lowcarbon.model.entity.User;
import com.campus.lowcarbon.model.enums.UserStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AuthServiceTest {

    private AppContext context;

    @BeforeEach
    void setUp() {
        context = TestSupport.reset();
    }

    @Test
    void loginRejectsBlankUnknownAndWrongPassword() {
        assertThrows(AuthException.class, () -> context.getAuthService().login("", "Test123456"));
        assertThrows(AuthException.class, () -> context.getAuthService().login("alice_auth", ""));
        assertThrows(AuthException.class, () -> context.getAuthService().login("nobody_auth", "Test123456"));

        User alice = TestSupport.register(context, "alice_auth");
        assertThrows(AuthException.class, () -> context.getAuthService().login("alice_auth", "Wrong123"));
        assertEquals(alice.getId(),
                context.getAuthService().login("alice_auth", "Test123456").getId());
    }

    @Test
    void loginRejectsDisabledAccount() {
        User alice = TestSupport.register(context, "alice_auth");
        User admin = TestSupport.admin(context);
        context.getAdminService().setUserStatus(alice.getId(), UserStatus.DISABLED, admin.getId());
        AuthException error = assertThrows(AuthException.class,
                () -> context.getAuthService().login("alice_auth", "Test123456"));
        assertTrue(error.getMessage().contains("禁用"));
    }

    @Test
    void registerValidatesFieldsAndDuplicates() {
        assertThrows(ValidationException.class,
                () -> context.getAuthService().register("ab", "Test123456", "Test123456"));
        assertThrows(ValidationException.class,
                () -> context.getAuthService().register("alice_auth", "short", "short"));
        assertThrows(ValidationException.class,
                () -> context.getAuthService().register("alice_auth", "Test123456", "Other123456"));
        TestSupport.register(context, "alice_auth");
        assertThrows(ValidationException.class,
                () -> context.getAuthService().register("alice_auth", "Test123456", "Test123456"));
    }

    @Test
    void registerFailuresAreAudited() {
        User admin = TestSupport.admin(context);
        assertThrows(ValidationException.class,
                () -> context.getAuthService().register("ab", "Test123456", "Test123456"));
        TestSupport.register(context, "alice_auth");
        assertThrows(ValidationException.class,
                () -> context.getAuthService().register("alice_auth", "Test123456", "Test123456"));

        assertTrue(context.getAdminService().searchLogs(
                        "REGISTER", null, null, null, 100, admin.getId())
                .stream().anyMatch(log -> "FAIL".equals(log.getResult())
                        && log.getUserId() == null));
    }

    @Test
    void changePasswordRequiresOldPasswordAndUpdatesLogin() {
        User alice = TestSupport.register(context, "alice_auth");
        assertThrows(AuthException.class,
                () -> context.getAuthService().changePassword(alice.getId(), "Wrong123", "New123456"));
        assertThrows(ValidationException.class,
                () -> context.getAuthService().changePassword(alice.getId(), "Test123456", "weak"));
        context.getAuthService().changePassword(alice.getId(), "Test123456", "New123456");
        assertThrows(AuthException.class,
                () -> context.getAuthService().login("alice_auth", "Test123456"));
        assertEquals(alice.getId(),
                context.getAuthService().login("alice_auth", "New123456").getId());
        assertThrows(AuthException.class,
                () -> context.getAuthService().changePassword(9999, "Test123456", "New123456"));
    }
}
