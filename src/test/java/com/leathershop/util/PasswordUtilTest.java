package com.leathershop.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PasswordUtilTest {

    // Hash mẫu trong database/init.sql cho tài khoản admin@atelierda.vn và khang@gmail.com
    private static final String SEED_BCRYPT_HASH =
            "$2a$10$vPPtv7pEqU6uo7dv5clvhuD5I6nslbK0cVtZzsLKf4VyD1BuJR9HG";

    @Test
    void hashAndVerifyShouldSucceedForValidPassword() {
        String hashed = PasswordUtil.hash("AtelierDa@2026");
        assertNotNull(hashed);
        assertNotEquals("AtelierDa@2026", hashed);
        assertTrue(PasswordUtil.verify("AtelierDa@2026", hashed));
        assertFalse(PasswordUtil.verify("WrongPassword", hashed));
    }

    @Test
    void seedHashInInitSqlShouldMatchDefaultPassword123456() {
        assertTrue(PasswordUtil.verify("123456", SEED_BCRYPT_HASH),
                "BCrypt hash trong database/init.sql phải khớp mật khẩu mẫu 123456");
    }

    @Test
    void hashShouldRejectBlankOrNullPassword() {
        assertThrows(IllegalArgumentException.class, () -> PasswordUtil.hash(null));
        assertThrows(IllegalArgumentException.class, () -> PasswordUtil.hash("   "));
    }

    @Test
    void verifyShouldSafelyReturnFalseOnMalformedInputs() {
        assertFalse(PasswordUtil.verify(null, SEED_BCRYPT_HASH));
        assertFalse(PasswordUtil.verify("123456", null));
        assertFalse(PasswordUtil.verify("123456", ""));
        assertFalse(PasswordUtil.verify("123456", "not-a-valid-bcrypt-hash"));
    }
}
