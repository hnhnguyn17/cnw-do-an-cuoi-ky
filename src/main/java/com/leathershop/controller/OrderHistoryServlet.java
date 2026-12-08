package com.leathershop.controller;

import com.leathershop.model.bo.OrderBO;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.sql.SQLException;

@WebServlet("/orders")
public class OrderHistoryServlet extends HttpServlet {

    private final OrderBO orderBO = new OrderBO();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        Long userId = (Long) req.getAttribute("currentUserId");
        if (userId == null) {
            resp.sendRedirect(req.getContextPath() + "/login?redirect=/orders");
            return;
        }
        try {
            req.setAttribute("orders", orderBO.getOrdersByUser(userId));
            req.getRequestDispatcher("/WEB-INF/views/orders.jsp").forward(req, resp);
        } catch (SQLException e) {
            throw new ServletException("Lỗi tải lịch sử đơn hàng", e);
        }
    }
}
