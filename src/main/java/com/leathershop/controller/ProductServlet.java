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
                Product product = productBO.getProductById(id);
                if (product == null) {
                    resp.sendError(HttpServletResponse.SC_NOT_FOUND, "Không tìm thấy sản phẩm đồ da này.");
                    return;
                }
                req.setAttribute("product", product);
                req.getRequestDispatcher("/WEB-INF/views/product-detail.jsp").forward(req, resp);
                return;
            }

            String category = req.getParameter("category");
            String keyword = req.getParameter("q");
            String sort = req.getParameter("sort");
            req.setAttribute("products", productBO.searchProducts(category, keyword, sort));
            req.setAttribute("selectedCategory", category);
            req.setAttribute("keyword", keyword);
            req.setAttribute("sort", sort);
            req.getRequestDispatcher("/WEB-INF/views/products.jsp").forward(req, resp);
        } catch (SQLException e) {
            throw new ServletException("Lỗi truy vấn sản phẩm", e);
        }
    }

    private long parseLong(String value, long fallback) {
        try {
            return Long.parseLong(value);
        } catch (NumberFormatException e) {
            return fallback;
        }
    }
}
