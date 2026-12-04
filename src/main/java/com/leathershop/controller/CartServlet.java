package com.leathershop.controller;

import com.leathershop.model.bean.CartItem;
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
            List<CartItem> items = CartCookieUtil.loadCartItems(req, productBO);
            req.setAttribute("cartItems", items);
            req.setAttribute("cartTotal", CartCookieUtil.calculateTotal(items));
            req.getRequestDispatcher("/WEB-INF/views/cart.jsp").forward(req, resp);
        } catch (SQLException e) {
            throw new ServletException("Lỗi tải giỏ hàng", e);
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String action = req.getParameter("action");
        long productId = parseLong(req.getParameter("productId"), 0);
        int quantity = parseInt(req.getParameter("quantity"), 1);

        Map<Long, Integer> cartMap = CartCookieUtil.readCartMap(req);

        if ("add".equals(action) && productId > 0) {
            int current = cartMap.getOrDefault(productId, 0);
            cartMap.put(productId, current + Math.max(1, quantity));
        } else if ("update".equals(action) && productId > 0) {
            if (quantity <= 0) {
                cartMap.remove(productId);
            } else {
                cartMap.put(productId, quantity);
            }
        } else if ("remove".equals(action) && productId > 0) {
            cartMap.remove(productId);
        } else if ("clear".equals(action)) {
            cartMap.clear();
        }

        CartCookieUtil.writeCartMap(resp, cartMap);
        resp.sendRedirect(req.getContextPath() + "/cart");
    }

    private long parseLong(String val, long fallback) {
        try {
            return Long.parseLong(val);
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private int parseInt(String val, int fallback) {
        try {
            return Integer.parseInt(val);
        } catch (NumberFormatException e) {
            return fallback;
        }
    }
}
