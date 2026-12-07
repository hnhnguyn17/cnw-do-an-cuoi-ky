package com.leathershop.filter;

import com.leathershop.config.AppConfig;
import com.leathershop.util.JwtUtil;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/**
 * Giải mã JWT từ HttpOnly Cookie để nhận diện người dùng trên mọi Tomcat node,
 * đồng thời bảo vệ các route yêu cầu đăng nhập (/checkout, /orders) và quyền quản trị (/admin).
 */
@WebFilter(filterName = "JwtAuthFilter", urlPatterns = "/*")
public class JwtAuthFilter implements Filter {

    public static final String AUTH_COOKIE_NAME = "AUTH_TOKEN";

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse resp = (HttpServletResponse) response;

        String token = extractCookie(req, AUTH_COOKIE_NAME);
        if (token != null && !token.isBlank()) {
            try {
                Claims claims = JwtUtil.parseToken(token);
                req.setAttribute("currentUserId", Long.parseLong(claims.getSubject()));
                req.setAttribute("currentUserEmail", claims.get("email", String.class));
                req.setAttribute("currentUserName", claims.get("fullName", String.class));
                req.setAttribute("currentUserRole", claims.get("role", String.class));
            } catch (JwtException | IllegalArgumentException e) {
                clearAuthCookie(req, resp);
            }
        }

        String path = req.getServletPath();
        if (path == null) {
            path = "";
        }
        Long userId = (Long) req.getAttribute("currentUserId");
        String role = (String) req.getAttribute("currentUserRole");

        if (path.startsWith("/checkout") || path.startsWith("/orders")) {
            if (userId == null) {
                resp.sendRedirect(req.getContextPath() + "/login?redirect=" + encodeRedirectTarget(req, path));
                return;
            }
        }

        if (path.startsWith("/admin")) {
            if (userId == null) {
                resp.sendRedirect(req.getContextPath() + "/login?redirect=" + encodeRedirectTarget(req, "/admin"));
                return;
            }
            if (!"ADMIN".equals(role)) {
                resp.sendError(HttpServletResponse.SC_FORBIDDEN, "Bạn không có quyền truy cập trang quản trị.");
                return;
            }
        }

        chain.doFilter(request, response);
    }

    private String encodeRedirectTarget(HttpServletRequest req, String path) {
        String query = req.getQueryString();
        String fullTarget = (query != null && !query.isBlank()) ? path + "?" + query : path;
        return URLEncoder.encode(fullTarget, StandardCharsets.UTF_8);
    }

    private String extractCookie(HttpServletRequest req, String name) {
        Cookie[] cookies = req.getCookies();
        if (cookies == null) {
            return null;
        }
        for (Cookie cookie : cookies) {
            if (name.equals(cookie.getName())) {
                return cookie.getValue();
            }
        }
        return null;
    }

    private void clearAuthCookie(HttpServletRequest req, HttpServletResponse resp) {
        Cookie cookie = new Cookie(AUTH_COOKIE_NAME, "");
        cookie.setHttpOnly(true);
        cookie.setPath("/");
        cookie.setMaxAge(0);
        cookie.setAttribute("SameSite", "Lax");
        if (AppConfig.isCookieSecure() || "https".equalsIgnoreCase(req.getHeader("X-Forwarded-Proto"))) {
            cookie.setSecure(true);
        }
        resp.addCookie(cookie);
    }
}
