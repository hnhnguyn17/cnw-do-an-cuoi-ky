package com.leathershop.config;

/**
 * Cấu hình tập trung đọc từ biến môi trường (Docker / Tomcat) với giá trị mặc định cho local.
 */
public final class AppConfig {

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
        return getEnv("JWT_SECRET", "AtelierDaSuperSecretKeyForJwtSigning2026MustBeAtLeast32Bytes!");
    }

    public static String getInstanceId() {
        return getEnv("INSTANCE_ID", "local-tomcat");
    }

    private static String getEnv(String key, String defaultValue) {
        String val = System.getenv(key);
        return (val != null && !val.isBlank()) ? val.trim() : defaultValue;
    }
}
