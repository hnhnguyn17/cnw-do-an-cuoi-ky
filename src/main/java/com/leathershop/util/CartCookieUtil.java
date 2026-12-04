package com.leathershop.util;

import com.leathershop.model.bean.CartItem;
import com.leathershop.model.bean.Product;
import com.leathershop.model.bo.ProductBO;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.math.BigDecimal;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Lưu trữ giỏ hàng dưới dạng Cookie (productId:quantity,...) để hoạt động đồng nhất
 * khi Nginx Load Balancer điều phối request qua lại giữa nhiều Tomcat node (Stateless).
 */
public final class CartCookieUtil {

    public static final String CART_COOKIE_NAME = "CART_ITEMS";
    private static final int MAX_AGE_SECONDS = 7 * 24 * 60 * 60;

    private CartCookieUtil() {
    }

    public static Map<Long, Integer> readCartMap(HttpServletRequest req) {
        Map<Long, Integer> map = new LinkedHashMap<>();
        Cookie[] cookies = req.getCookies();
        if (cookies == null) {
            return map;
        }
        for (Cookie cookie : cookies) {
            if (CART_COOKIE_NAME.equals(cookie.getName()) && cookie.getValue() != null && !cookie.getValue().isBlank()) {
                String decoded = URLDecoder.decode(cookie.getValue(), StandardCharsets.UTF_8);
                for (String entry : decoded.split(",")) {
                    String[] parts = entry.split(":");
                    if (parts.length == 2) {
                        try {
                            long productId = Long.parseLong(parts[0]);
                            int qty = Integer.parseInt(parts[1]);
                            if (productId > 0 && qty > 0) {
                                map.put(productId, qty);
                            }
                        } catch (NumberFormatException ignored) {
                        }
                    }
                }
            }
        }
        return map;
    }

    public static void writeCartMap(HttpServletResponse resp, Map<Long, Integer> map) {
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<Long, Integer> entry : map.entrySet()) {
            if (entry.getValue() > 0) {
                if (sb.length() > 0) {
                    sb.append(",");
                }
                sb.append(entry.getKey()).append(":").append(entry.getValue());
            }
        }
        String encoded = URLEncoder.encode(sb.toString(), StandardCharsets.UTF_8);
        Cookie cookie = new Cookie(CART_COOKIE_NAME, encoded);
        cookie.setPath("/");
        cookie.setHttpOnly(true);
        cookie.setMaxAge(sb.length() > 0 ? MAX_AGE_SECONDS : 0);
        resp.addCookie(cookie);
    }

    public static List<CartItem> loadCartItems(HttpServletRequest req, ProductBO productBO) throws SQLException {
        Map<Long, Integer> map = readCartMap(req);
        List<CartItem> items = new ArrayList<>();
        for (Map.Entry<Long, Integer> entry : map.entrySet()) {
            Product product = productBO.getProductById(entry.getKey());
            if (product != null && product.getStock() > 0) {
                int qty = Math.min(entry.getValue(), product.getStock());
                items.add(new CartItem(product, qty));
            }
        }
        return items;
    }

    public static BigDecimal calculateTotal(List<CartItem> items) {
        BigDecimal total = BigDecimal.ZERO;
        for (CartItem item : items) {
            total = total.add(item.getSubtotal());
        }
        return total;
    }
}
