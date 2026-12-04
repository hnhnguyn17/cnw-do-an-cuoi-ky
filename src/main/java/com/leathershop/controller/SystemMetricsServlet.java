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
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * API phục vụ kiểm chứng trực tiếp Load Balancing (Nginx -> node-1/node-2)
 * và trạng thái CustomConnectionPool.
 */
@WebServlet("/api/system/metrics")
public class SystemMetricsServlet extends HttpServlet {

    private final Gson gson = new Gson();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("application/json; charset=UTF-8");

        PoolStats stats = CustomConnectionPool.getInstance().getStats();
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("instanceId", AppConfig.getInstanceId());
        payload.put("connectionPool", stats);
        payload.put("timestamp", System.currentTimeMillis());

        resp.getWriter().write(gson.toJson(payload));
    }
}
