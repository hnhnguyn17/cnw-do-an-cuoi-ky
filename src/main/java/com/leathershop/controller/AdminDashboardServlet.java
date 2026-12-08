package com.leathershop.controller;

import com.leathershop.config.AppConfig;
import com.leathershop.model.bo.OrderBO;
import com.leathershop.model.bo.ProductBO;
import com.leathershop.pool.CustomConnectionPool;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.math.BigDecimal;
import java.sql.SQLException;

@WebServlet("/admin")
public class AdminDashboardServlet extends HttpServlet {

    private final ProductBO productBO = new ProductBO();
    private final OrderBO orderBO = new OrderBO();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        try {
            req.setAttribute("categories", productBO.getAllCategories());
            req.setAttribute("products", productBO.searchProducts(null, null, null));
            req.setAttribute("orders", orderBO.getAllOrders());
            req.setAttribute("poolStats", CustomConnectionPool.getInstance().getStats());
            req.setAttribute("instanceId", AppConfig.getInstanceId());
            req.getRequestDispatcher("/WEB-INF/views/admin.jsp").forward(req, resp);
        } catch (SQLException e) {
            throw new ServletException("Lỗi tải trang quản trị", e);
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String action = req.getParameter("action");
        try {
            if ("createProduct".equals(action)) {
                long categoryId = parseRequiredLong(req.getParameter("categoryId"), "Danh mục");
                BigDecimal price = parseRequiredBigDecimal(req.getParameter("price"), "Giá bán");
                int stock = parseRequiredInt(req.getParameter("stock"), "Số lượng tồn kho");
                boolean featured = isChecked(req.getParameter("featured"));

                productBO.createProduct(
                        categoryId,
                        req.getParameter("name"),
                        req.getParameter("leatherType"),
                        req.getParameter("color"),
                        price,
                        stock,
                        req.getParameter("imageUrl"),
                        req.getParameter("description"),
                        featured
                );
            } else if ("updateProduct".equals(action)) {
                long productId = parseRequiredLong(req.getParameter("productId"), "Mã sản phẩm");
                long categoryId = parseRequiredLong(req.getParameter("categoryId"), "Danh mục");
                BigDecimal price = parseRequiredBigDecimal(req.getParameter("price"), "Giá bán");
                int stock = parseRequiredInt(req.getParameter("stock"), "Số lượng tồn kho");
                boolean featured = isChecked(req.getParameter("featured"));

                productBO.updateProduct(
                        productId,
                        categoryId,
                        req.getParameter("name"),
                        req.getParameter("leatherType"),
                        req.getParameter("color"),
                        price,
                        stock,
                        req.getParameter("imageUrl"),
                        req.getParameter("description"),
                        featured
                );
            } else if ("deleteProduct".equals(action)) {
                long productId = parseRequiredLong(req.getParameter("productId"), "Mã sản phẩm");
                productBO.deleteProduct(productId);
            } else if ("updateOrderStatus".equals(action)) {
                long orderId = parseRequiredLong(req.getParameter("orderId"), "Mã đơn hàng");
                orderBO.updateOrderStatus(orderId, req.getParameter("status"));
            } else {
                throw new IllegalArgumentException("Thao tác quản trị không hợp lệ.");
            }
            resp.sendRedirect(req.getContextPath() + "/admin?updated=1");
        } catch (IllegalArgumentException | SQLException e) {
            req.setAttribute("error", e.getMessage());
            doGet(req, resp);
        }
    }

    private boolean isChecked(String value) {
        return "on".equalsIgnoreCase(value) || "true".equalsIgnoreCase(value) || "1".equals(value);
    }

    private long parseRequiredLong(String raw, String fieldLabel) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException(fieldLabel + " không được để trống.");
        }
        try {
            return Long.parseLong(raw.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(fieldLabel + " phải là số nguyên hợp lệ.");
        }
    }

    private int parseRequiredInt(String raw, String fieldLabel) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException(fieldLabel + " không được để trống.");
        }
        try {
            return Integer.parseInt(raw.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(fieldLabel + " phải là số nguyên hợp lệ.");
        }
    }

    private BigDecimal parseRequiredBigDecimal(String raw, String fieldLabel) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException(fieldLabel + " không được để trống.");
        }
        try {
            return new BigDecimal(raw.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(fieldLabel + " không phải định dạng số hợp lệ.");
        }
    }
}
