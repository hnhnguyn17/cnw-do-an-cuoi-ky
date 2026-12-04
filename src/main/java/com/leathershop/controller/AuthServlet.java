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

    private final AuthBO authBO = new AuthBO();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String path = req.getServletPath();
        if ("/logout".equals(path)) {
            Cookie cookie = new Cookie(JwtAuthFilter.AUTH_COOKIE_NAME, "");
            cookie.setHttpOnly(true);
            cookie.setPath("/");
            cookie.setMaxAge(0);
            resp.addCookie(cookie);
            resp.sendRedirect(req.getContextPath() + "/");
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
        try {
            if ("/register".equals(path)) {
                User user = authBO.register(
                        req.getParameter("fullName"),
                        req.getParameter("email"),
                        req.getParameter("password"),
                        req.getParameter("phone"),
                        req.getParameter("address")
                );
                issueAuthCookie(resp, user);
                resp.sendRedirect(req.getContextPath() + "/");
                return;
            }

            User user = authBO.login(req.getParameter("email"), req.getParameter("password"));
            issueAuthCookie(resp, user);

            String redirect = req.getParameter("redirect");
            if (redirect != null && redirect.startsWith("/") && !redirect.startsWith("//")) {
                resp.sendRedirect(req.getContextPath() + redirect);
            } else if ("ADMIN".equals(user.getRole())) {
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

    private void issueAuthCookie(HttpServletResponse resp, User user) {
        String token = JwtUtil.generateToken(user);
        Cookie cookie = new Cookie(JwtAuthFilter.AUTH_COOKIE_NAME, token);
        cookie.setHttpOnly(true);
        cookie.setPath("/");
        cookie.setMaxAge(24 * 60 * 60);
        resp.addCookie(cookie);
    }
}
