package com.leathershop.filter;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/**
 * Bổ sung các HTTP Security Headers chống Clickjacking, MIME Sniffing, XSS và cache dữ liệu nhạy cảm.
 */
@WebFilter(filterName = "SecurityHeaderFilter", urlPatterns = "/*")
public class SecurityHeaderFilter implements Filter {

    private static final String CSP_POLICY =
            "default-src 'self'; " +
            "img-src 'self' https: data:; " +
            "style-src 'self' 'unsafe-inline' https://fonts.googleapis.com; " +
            "font-src 'self' https://fonts.gstatic.com; " +
            "script-src 'self' 'unsafe-inline'; " +
            "frame-ancestors 'none'; " +
            "base-uri 'self'; " +
            "form-action 'self';";

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        if (response instanceof HttpServletResponse httpResp) {
            httpResp.setHeader("X-Content-Type-Options", "nosniff");
            httpResp.setHeader("X-Frame-Options", "DENY");
            httpResp.setHeader("X-XSS-Protection", "1; mode=block");
            httpResp.setHeader("Referrer-Policy", "strict-origin-when-cross-origin");
            httpResp.setHeader("Permissions-Policy", "geolocation=(), microphone=(), camera=()");
            httpResp.setHeader("Content-Security-Policy", CSP_POLICY);

            if (request instanceof HttpServletRequest httpReq) {
                String path = httpReq.getServletPath();
                if (path != null && isSensitivePath(path)) {
                    httpResp.setHeader("Cache-Control", "no-store, no-cache, must-revalidate");
                    httpResp.setHeader("Pragma", "no-cache");
                }
            }
        }
        chain.doFilter(request, response);
    }

    private boolean isSensitivePath(String path) {
        return path.startsWith("/admin")
                || path.startsWith("/checkout")
                || path.startsWith("/orders")
                || path.startsWith("/login")
                || path.startsWith("/register");
    }
}
