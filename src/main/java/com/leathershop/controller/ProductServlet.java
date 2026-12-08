package com.leathershop.controller;

import com.leathershop.model.bean.Product;
import com.leathershop.model.bo.ProductBO;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.sql.SQLException;

@WebServlet(urlPatterns = {"/products", "/product-detail"})
public class ProductServlet extends HttpServlet {

    private final ProductBO productBO = new ProductBO();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String path = req.getServletPath();
        try {
            req.setAttribute("categories", productBO.getAllCategories());

            if ("/product-detail".equals(path)) {
                long id = parseLong(req.getParameter("id"), 0);
                Product product = id > 0 ? productBO.getProductById(id) : null;
                if (product == null) {
                    resp.sendError(HttpServletResponse.SC_NOT_FOUND, "Không tìm thấy sản phẩm đồ da này.");
                    return;
                }
                req.setAttribute("product", product);
                req.getRequestDispatcher("/WEB-INF/views/product-detail.jsp").forward(req, resp);
                return;
            }

            String category = trimOrNull(req.getParameter("category"));
            String keyword = trimOrNull(req.getParameter("q"));
            String sort = sanitizeSort(req.getParameter("sort"));
            req.setAttribute("products", productBO.searchProducts(category, keyword, sort));
            req.setAttribute("selectedCategory", category);
            req.setAttribute("keyword", keyword);
            req.setAttribute("sort", sort);
            req.getRequestDispatcher("/WEB-INF/views/products.jsp").forward(req, resp);
        } catch (SQLException e) {
            throw new ServletException("Lỗi truy vấn sản phẩm", e);
        }
    }

    private String sanitizeSort(String sort) {
        if ("price_asc".equals(sort) || "price_desc".equals(sort)) {
            return sort;
        }
        return "";
    }

    private String trimOrNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private long parseLong(String value, long fallback) {
        if (value == null || value.isBlank()) {
            return fallback;
        }
        try {
            return Long.parseLong(value.trim());
        } catch (NumberFormatException e) {
            return fallback;
        }
    }
}
