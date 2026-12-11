package com.leathershop.config;

import java.nio.charset.StandardCharsets;

/**
 * Cấu hình tập trung đọc từ biến môi trường (Docker / Tomcat) hoặc JVM system properties,
 * với giá trị mặc định an toàn cho môi trường local.
 */
public final class AppConfig {

    private static final int MIN_JWT_SECRET_BYTES = 32;

    private AppConfig() {
    }

    public static String getDbUrl() {
        return getEnv("DB_URL",
                "jdbc:mysql://localhost:3306/leathershop_db?useUnicode=true&characterEncoding=UTF-8&serverTimezone=Asia/Ho_Chi_Minh&allowPublicKeyRetrieval=true&useSSL=false");
    }

    public static String getDbUser() {
        return getEnv("DB_USER", "root");
    }

    public static String getDbPass() {
        return getEnv("DB_PASS", "rootpassword");
    }

    public static String getJwtSecret() {
        String secret = getEnv("JWT_SECRET", "AtelierDaSuperSecretKeyForJwtSigning2026MustBeAtLeast32Bytes!");
        if (secret.getBytes(StandardCharsets.UTF_8).length < MIN_JWT_SECRET_BYTES) {
            throw new IllegalStateException("JWT_SECRET phải có độ dài tối thiểu " + MIN_JWT_SECRET_BYTES + " bytes.");
        }
        return secret;
    }

    public static String getInstanceId() {
        return getEnv("INSTANCE_ID", "local-tomcat");
    }

    public static int getPoolMinSize() {
        return Math.max(1, getIntEnv("POOL_MIN_SIZE", 5));
    }

    public static int getPoolMaxSize() {
        int min = getPoolMinSize();
        return Math.max(min, getIntEnv("POOL_MAX_SIZE", 20));
    }

    public static long getPoolWaitTimeoutSeconds() {
        return Math.max(1L, getIntEnv("POOL_WAIT_TIMEOUT_SEC", 5));
    }

    public static boolean isCookieSecure() {
        return Boolean.parseBoolean(getEnv("COOKIE_SECURE", "false"));
    }

    private static int getIntEnv(String key, int defaultValue) {
        String raw = getEnv(key, String.valueOf(defaultValue));
        try {
            return Integer.parseInt(raw);
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    private static String getEnv(String key, String defaultValue) {
        String prop = System.getProperty(key);
        if (prop != null && !prop.isBlank()) {
            return prop.trim();
        }
        String val = System.getenv(key);
        return (val != null && !val.isBlank()) ? val.trim() : defaultValue;
    }
}
