package com.leathershop.controller;

import com.leathershop.filter.JwtAuthFilter;
import com.leathershop.model.bean.User;
import com.leathershop.model.bo.AuthBO;
import com.leathershop.util.JwtUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.sql.SQLException;

@WebServlet(urlPatterns = {"/login", "/register", "/logout"})
public class AuthServlet extends HttpServlet {

    private static final int AUTH_COOKIE_MAX_AGE = 24 * 60 * 60;

    private final AuthBO authBO = new AuthBO();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String path = req.getServletPath();
        if ("/logout".equals(path)) {
            clearAuthCookie(req, resp);
            resp.sendRedirect(req.getContextPath() + "/");
            return;
        }

        if (req.getAttribute("currentUserId") != null) {
            String role = (String) req.getAttribute("currentUserRole");
            String target = User.ROLE_ADMIN.equals(role) ? "/admin" : "/";
            resp.sendRedirect(req.getContextPath() + target);
            return;
        }

        if ("/register".equals(path)) {
            req.getRequestDispatcher("/WEB-INF/views/register.jsp").forward(req, resp);
            return;
        }
        req.getRequestDispatcher("/WEB-INF/views/login.jsp").forward(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String path = req.getServletPath();
        if ("/logout".equals(path)) {
            clearAuthCookie(req, resp);
            resp.sendRedirect(req.getContextPath() + "/");
            return;
        }

        try {
            if ("/register".equals(path)) {
                User user = authBO.register(
                        req.getParameter("fullName"),
                        req.getParameter("email"),
                        req.getParameter("password"),
                        req.getParameter("phone"),
                        req.getParameter("address")
                );
                issueAuthCookie(req, resp, user);
                resp.sendRedirect(req.getContextPath() + "/");
                return;
            }

            User user = authBO.login(req.getParameter("email"), req.getParameter("password"));
            issueAuthCookie(req, resp, user);

            String redirect = req.getParameter("redirect");
            if (isSafeRedirect(redirect)) {
                resp.sendRedirect(req.getContextPath() + redirect);
            } else if (user.isAdmin()) {
                resp.sendRedirect(req.getContextPath() + "/admin");
            } else {
                resp.sendRedirect(req.getContextPath() + "/");
            }
        } catch (IllegalArgumentException e) {
            req.setAttribute("error", e.getMessage());
            String view = "/register".equals(path) ? "/WEB-INF/views/register.jsp" : "/WEB-INF/views/login.jsp";
            req.getRequestDispatcher(view).forward(req, resp);
        } catch (SQLException e) {
            throw new ServletException("Lỗi xác thực tài khoản", e);
        }
    }

    private void issueAuthCookie(HttpServletRequest req, HttpServletResponse resp, User user) {
        String token = JwtUtil.generateToken(user);
        Cookie cookie = buildAuthCookie(req, token, AUTH_COOKIE_MAX_AGE);
        resp.addCookie(cookie);
    }

    private void clearAuthCookie(HttpServletRequest req, HttpServletResponse resp) {
        Cookie cookie = buildAuthCookie(req, "", 0);
        resp.addCookie(cookie);
    }

    private Cookie buildAuthCookie(HttpServletRequest req, String value, int maxAge) {
        Cookie cookie = new Cookie(JwtAuthFilter.AUTH_COOKIE_NAME, value);
        cookie.setHttpOnly(true);
        cookie.setPath("/");
        cookie.setMaxAge(maxAge);
        cookie.setAttribute("SameSite", "Lax");
        if (req.isSecure() || "https".equalsIgnoreCase(req.getHeader("X-Forwarded-Proto"))) {
            cookie.setSecure(true);
        }
        return cookie;
    }

    private boolean isSafeRedirect(String redirect) {
        if (redirect == null || redirect.isBlank()) {
            return false;
        }
        return redirect.startsWith("/")
                && !redirect.startsWith("//")
                && !redirect.startsWith("/\\")
                && !redirect.contains("\r")
                && !redirect.contains("\n");
    }
}
