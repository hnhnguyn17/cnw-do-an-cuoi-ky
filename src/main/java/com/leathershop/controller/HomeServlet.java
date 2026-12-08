package com.leathershop.controller;

import com.leathershop.model.bo.ProductBO;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.sql.SQLException;

@WebServlet(urlPatterns = {"", "/home"})
public class HomeServlet extends HttpServlet {

    private static final int FEATURED_LIMIT = 6;

    private final ProductBO productBO = new ProductBO();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        try {
            req.setAttribute("categories", productBO.getAllCategories());
            req.setAttribute("featuredProducts", productBO.getFeaturedProducts(FEATURED_LIMIT));
            req.getRequestDispatcher("/WEB-INF/views/home.jsp").forward(req, resp);
        } catch (SQLException e) {
            throw new ServletException("Lỗi tải dữ liệu trang chủ", e);
        }
    }
}
