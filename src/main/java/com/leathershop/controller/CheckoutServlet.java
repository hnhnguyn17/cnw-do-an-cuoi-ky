package com.leathershop.controller;

import com.leathershop.model.bean.CartItem;
import com.leathershop.model.bean.User;
import com.leathershop.model.bo.AuthBO;
import com.leathershop.model.bo.OrderBO;
import com.leathershop.model.bo.ProductBO;
import com.leathershop.util.CartCookieUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.sql.SQLException;
import java.util.Collections;
import java.util.List;

@WebServlet("/checkout")
public class CheckoutServlet extends HttpServlet {

    private final ProductBO productBO = new ProductBO();
    private final OrderBO orderBO = new OrderBO();
    private final AuthBO authBO = new AuthBO();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        Long userId = (Long) req.getAttribute("currentUserId");
        if (userId == null) {
            resp.sendRedirect(req.getContextPath() + "/login?redirect=/checkout");
            return;
        }
        try {
            List<CartItem> items = CartCookieUtil.loadAndSyncCartItems(req, resp, productBO);
            if (items.isEmpty()) {
                resp.sendRedirect(req.getContextPath() + "/cart");
                return;
            }
            User user = authBO.getUserById(userId);
            if (user == null) {
                resp.sendRedirect(req.getContextPath() + "/logout");
                return;
            }
            applySubmittedFields(req, user);
            req.setAttribute("user", user);
            req.setAttribute("cartItems", items);
            req.setAttribute("cartTotal", CartCookieUtil.calculateTotal(items));
            req.getRequestDispatcher("/WEB-INF/views/checkout.jsp").forward(req, resp);
        } catch (SQLException e) {
            throw new ServletException("Lỗi tải trang thanh toán", e);
        }
    }

    private void applySubmittedFields(HttpServletRequest req, User user) {
        if (!"POST".equalsIgnoreCase(req.getMethod())) {
            return;
        }
        String submittedName = req.getParameter("receiverName");
        String submittedPhone = req.getParameter("receiverPhone");
        String submittedAddress = req.getParameter("shippingAddress");
        if (submittedName != null) {
            user.setFullName(submittedName);
        }
        if (submittedPhone != null) {
            user.setPhone(submittedPhone);
        }
        if (submittedAddress != null) {
            user.setAddress(submittedAddress);
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        Long userId = (Long) req.getAttribute("currentUserId");
        if (userId == null) {
            resp.sendRedirect(req.getContextPath() + "/login?redirect=/checkout");
            return;
        }
        try {
            List<CartItem> items = CartCookieUtil.loadCartItems(req, productBO);
            if (items.isEmpty()) {
                resp.sendRedirect(req.getContextPath() + "/cart");
                return;
            }
            orderBO.placeOrder(
                    userId,
                    req.getParameter("receiverName"),
                    req.getParameter("receiverPhone"),
                    req.getParameter("shippingAddress"),
                    req.getParameter("note"),
                    items
            );
            CartCookieUtil.writeCartMap(req, resp, Collections.emptyMap());
            resp.sendRedirect(req.getContextPath() + "/orders?success=1");
        } catch (IllegalArgumentException | SQLException e) {
            req.setAttribute("error", e.getMessage());
            doGet(req, resp);
        }
    }
}
