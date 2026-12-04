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
                long categoryId = Long.parseLong(req.getParameter("categoryId"));
                BigDecimal price = new BigDecimal(req.getParameter("price"));
                int stock = Integer.parseInt(req.getParameter("stock"));
                boolean featured = "on".equals(req.getParameter("featured")) || "true".equals(req.getParameter("featured"));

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
            } else if ("deleteProduct".equals(action)) {
                long productId = Long.parseLong(req.getParameter("productId"));
                productBO.deleteProduct(productId);
            } else if ("updateOrderStatus".equals(action)) {
                long orderId = Long.parseLong(req.getParameter("orderId"));
                orderBO.updateOrderStatus(orderId, req.getParameter("status"));
            }
            resp.sendRedirect(req.getContextPath() + "/admin?updated=1");
        } catch (IllegalArgumentException | SQLException e) {
            req.setAttribute("error", e.getMessage());
            doGet(req, resp);
        }
    }
}
