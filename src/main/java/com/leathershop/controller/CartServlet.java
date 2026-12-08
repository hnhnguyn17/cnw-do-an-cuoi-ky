package com.leathershop.controller;

import com.leathershop.model.bean.CartItem;
import com.leathershop.model.bean.Product;
import com.leathershop.model.bo.ProductBO;
import com.leathershop.util.CartCookieUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;

@WebServlet("/cart")
public class CartServlet extends HttpServlet {

    private final ProductBO productBO = new ProductBO();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        try {
            List<CartItem> items = CartCookieUtil.loadAndSyncCartItems(req, resp, productBO);
            req.setAttribute("cartItems", items);
            req.setAttribute("cartTotal", CartCookieUtil.calculateTotal(items));
            req.getRequestDispatcher("/WEB-INF/views/cart.jsp").forward(req, resp);
        } catch (SQLException e) {
            throw new ServletException("Lỗi tải giỏ hàng", e);
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String action = req.getParameter("action");
        long productId = parseLong(req.getParameter("productId"), 0);
        int quantity = parseInt(req.getParameter("quantity"), 1);

        Map<Long, Integer> cartMap = CartCookieUtil.readCartMap(req);

        try {
            if ("add".equals(action) && productId > 0) {
                Product product = productBO.getProductById(productId);
                if (product != null && product.isInStock()) {
                    int current = cartMap.getOrDefault(productId, 0);
                    int nextQty = Math.min(current + Math.max(1, quantity), product.getStock());
                    cartMap.put(productId, nextQty);
                } else {
                    cartMap.remove(productId);
                }
            } else if ("update".equals(action) && productId > 0) {
                if (quantity <= 0) {
                    cartMap.remove(productId);
                } else {
                    Product product = productBO.getProductById(productId);
                    if (product != null && product.isInStock()) {
                        cartMap.put(productId, Math.min(quantity, product.getStock()));
                    } else {
                        cartMap.remove(productId);
                    }
                }
            } else if ("remove".equals(action) && productId > 0) {
                cartMap.remove(productId);
            } else if ("clear".equals(action)) {
                cartMap.clear();
            }
        } catch (SQLException e) {
            throw new ServletException("Lỗi cập nhật giỏ hàng", e);
        }

        CartCookieUtil.writeCartMap(req, resp, cartMap);
        resp.sendRedirect(req.getContextPath() + "/cart");
    }

    private long parseLong(String val, long fallback) {
        if (val == null || val.isBlank()) {
            return fallback;
        }
        try {
            return Long.parseLong(val.trim());
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private int parseInt(String val, int fallback) {
        if (val == null || val.isBlank()) {
            return fallback;
        }
        try {
            return Integer.parseInt(val.trim());
        } catch (NumberFormatException e) {
            return fallback;
        }
    }
}
