package com.leathershop.util;

import com.leathershop.config.AppConfig;
import com.leathershop.model.bean.User;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class JwtUtilTest {

    private User sampleUser(String role) {
        User user = new User();
        user.setId(42L);
        user.setFullName("Nguyễn Minh Khang");
        user.setEmail("khang@gmail.com");
        user.setRole(role);
        return user;
    }

    @Test
    void generateAndParseTokenShouldPreserveClaims() {
        User user = sampleUser("ADMIN");
        String token = JwtUtil.generateToken(user);

        Claims claims = JwtUtil.parseToken(token);
        assertEquals("42", claims.getSubject());
        assertEquals("khang@gmail.com", claims.get("email", String.class));
        assertEquals("Nguyễn Minh Khang", claims.get("fullName", String.class));
        assertEquals("ADMIN", claims.get("role", String.class));
        assertEquals(JwtUtil.ISSUER, claims.getIssuer());
        assertNotNull(claims.getExpiration());
    }

    @Test
    void parseTokenShouldRejectTamperedOrBlankTokens() {
        String token = JwtUtil.generateToken(sampleUser("CUSTOMER"));
        String tampered = token.substring(0, token.length() - 4) + "XXXX";

        assertThrows(JwtException.class, () -> JwtUtil.parseToken(tampered));
        assertThrows(JwtException.class, () -> JwtUtil.parseToken(""));
        assertThrows(JwtException.class, () -> JwtUtil.parseToken(null));
    }

    @Test
    void generateTokenShouldRejectInvalidUser() {
        assertThrows(IllegalArgumentException.class, () -> JwtUtil.generateToken(null));
        User incomplete = new User();
        assertThrows(IllegalArgumentException.class, () -> JwtUtil.generateToken(incomplete));
    }

    @Test
    void appConfigShouldRejectWeakJwtSecret() {
        System.setProperty("JWT_SECRET", "too-short-secret");
        try {
            assertThrows(IllegalStateException.class, AppConfig::getJwtSecret);
        } finally {
            System.clearProperty("JWT_SECRET");
        }
    }
}
