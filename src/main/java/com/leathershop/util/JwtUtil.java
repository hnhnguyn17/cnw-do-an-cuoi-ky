package com.leathershop.util;

import com.leathershop.config.AppConfig;
import com.leathershop.model.bean.User;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

/**
 * Tiện ích tạo và xác thực JWT phục vụ xác thực Stateless giữa nhiều Tomcat node.
 */
public final class JwtUtil {

    public static final String ISSUER = "atelier-da";
    private static final long EXPIRATION_MS = 24 * 60 * 60 * 1000L; // 24 giờ

    private JwtUtil() {
    }

    private static SecretKey getSigningKey() {
        byte[] keyBytes = AppConfig.getJwtSecret().getBytes(StandardCharsets.UTF_8);
        return Keys.hmacShaKeyFor(keyBytes);
    }

    public static String generateToken(User user) {
        if (user == null || user.getId() <= 0 || user.getEmail() == null || user.getRole() == null) {
            throw new IllegalArgumentException("Thông tin người dùng không hợp lệ để cấp JWT.");
        }
        Date now = new Date();
        Date expiry = new Date(now.getTime() + EXPIRATION_MS);

        return Jwts.builder()
                .issuer(ISSUER)
                .subject(String.valueOf(user.getId()))
                .claim("email", user.getEmail())
                .claim("fullName", user.getFullName() != null ? user.getFullName() : "")
                .claim("role", user.getRole())
                .issuedAt(now)
                .expiration(expiry)
                .signWith(getSigningKey())
                .compact();
    }

    public static Claims parseToken(String token) throws JwtException {
        if (token == null || token.isBlank()) {
            throw new JwtException("JWT rỗng.");
        }
        Claims claims = Jwts.parser()
                .requireIssuer(ISSUER)
                .verifyWith(getSigningKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();

        if (claims.getSubject() == null || claims.get("role", String.class) == null) {
            throw new JwtException("JWT thiếu thông tin định danh hoặc phân quyền.");
        }
        return claims;
    }
}
