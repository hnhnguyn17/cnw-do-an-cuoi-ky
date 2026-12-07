package com.leathershop.controller;

import com.google.gson.Gson;
import com.leathershop.config.AppConfig;
import com.leathershop.pool.CustomConnectionPool;
import com.leathershop.pool.PoolStats;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * API phục vụ kiểm chứng trực tiếp Load Balancing (Nginx -> node-1/node-2),
 * trạng thái CustomConnectionPool và healthcheck cho Docker/Nginx.
 */
@WebServlet(urlPatterns = {"/api/system/metrics", "/health"})
public class SystemMetricsServlet extends HttpServlet {

    private final Gson gson = new Gson();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("application/json; charset=UTF-8");
        resp.setHeader("Cache-Control", "no-store, no-cache, must-revalidate");
        resp.setHeader("Pragma", "no-cache");

        String path = req.getServletPath();
        if ("/health".equals(path)) {
            handleHealth(req, resp);
            return;
        }

        PoolStats stats = CustomConnectionPool.getInstance().getStats();
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("status", "UP");
        payload.put("instanceId", AppConfig.getInstanceId());
        payload.put("connectionPool", stats);
        payload.put("timestamp", System.currentTimeMillis());

        resp.getWriter().write(gson.toJson(payload));
    }

    private void handleHealth(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("instanceId", AppConfig.getInstanceId());
        payload.put("timestamp", System.currentTimeMillis());

        boolean checkDb = "true".equalsIgnoreCase(req.getParameter("db"));
        if (checkDb) {
            Connection conn = null;
            try {
                conn = CustomConnectionPool.getInstance().getConnection();
                boolean valid = conn != null && conn.isValid(2);
                payload.put("database", valid ? "UP" : "DOWN");
                if (!valid) {
                    payload.put("status", "DEGRADED");
                    resp.setStatus(HttpServletResponse.SC_SERVICE_UNAVAILABLE);
                } else {
                    payload.put("status", "UP");
                }
            } catch (SQLException e) {
                payload.put("status", "DOWN");
                payload.put("database", "DOWN");
                resp.setStatus(HttpServletResponse.SC_SERVICE_UNAVAILABLE);
            } finally {
                CustomConnectionPool.getInstance().releaseConnection(conn);
            }
        } else {
            payload.put("status", "UP");
            payload.put("connectionPool", CustomConnectionPool.getInstance().getStats());
        }

        resp.getWriter().write(gson.toJson(payload));
    }
}
