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
    private static final int MAX_CART_ENTRIES = 50;
    private static final int MAX_ITEM_QUANTITY = 999;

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
                String decoded;
                try {
                    decoded = URLDecoder.decode(cookie.getValue(), StandardCharsets.UTF_8);
                } catch (IllegalArgumentException e) {
                    return map;
                }
                for (String entry : decoded.split(",")) {
                    if (map.size() >= MAX_CART_ENTRIES) {
                        break;
                    }
                    String[] parts = entry.split(":");
                    if (parts.length == 2) {
                        try {
                            long productId = Long.parseLong(parts[0].trim());
                            int qty = Integer.parseInt(parts[1].trim());
                            if (productId > 0 && qty > 0) {
                                map.put(productId, Math.min(qty, MAX_ITEM_QUANTITY));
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
        writeCartMap(null, resp, map);
    }

    public static void writeCartMap(HttpServletRequest req, HttpServletResponse resp, Map<Long, Integer> map) {
        StringBuilder sb = new StringBuilder();
        int count = 0;
        if (map != null) {
            for (Map.Entry<Long, Integer> entry : map.entrySet()) {
                if (count >= MAX_CART_ENTRIES) {
                    break;
                }
                Long productId = entry.getKey();
                Integer qty = entry.getValue();
                if (productId != null && productId > 0 && qty != null && qty > 0) {
                    if (sb.length() > 0) {
                        sb.append(",");
                    }
                    sb.append(productId).append(":").append(Math.min(qty, MAX_ITEM_QUANTITY));
                    count++;
                }
            }
        }
        String encoded = URLEncoder.encode(sb.toString(), StandardCharsets.UTF_8);
        Cookie cookie = new Cookie(CART_COOKIE_NAME, encoded);
        cookie.setPath("/");
        cookie.setHttpOnly(true);
        cookie.setAttribute("SameSite", "Lax");
        if (isSecureRequest(req)) {
            cookie.setSecure(true);
        }
        cookie.setMaxAge(sb.length() > 0 ? MAX_AGE_SECONDS : 0);
        resp.addCookie(cookie);
    }

    public static List<CartItem> loadCartItems(HttpServletRequest req, ProductBO productBO) throws SQLException {
        return loadAndSyncCartItems(req, null, productBO);
    }

    /**
     * Tải danh sách sản phẩm trong giỏ bằng 1 câu SQL và tự động dọn/đồng bộ lại cookie
     * nếu có sản phẩm bị xóa, hết hàng hoặc số lượng vượt tồn kho thực tế.
     */
    public static List<CartItem> loadAndSyncCartItems(HttpServletRequest req, HttpServletResponse resp, ProductBO productBO)
            throws SQLException {
        Map<Long, Integer> map = readCartMap(req);
        List<CartItem> items = new ArrayList<>();
        if (map.isEmpty()) {
            return items;
        }
        Map<Long, Product> productsById = productBO.getProductsByIds(map.keySet());
        Map<Long, Integer> syncedMap = new LinkedHashMap<>();
        boolean dirty = false;

        for (Map.Entry<Long, Integer> entry : map.entrySet()) {
            Product product = productsById.get(entry.getKey());
            if (product != null && product.getStock() > 0) {
                int qty = Math.min(entry.getValue(), product.getStock());
                if (qty != entry.getValue()) {
                    dirty = true;
                }
                syncedMap.put(entry.getKey(), qty);
                items.add(new CartItem(product, qty));
            } else {
                dirty = true;
            }
        }

        if (dirty && resp != null) {
            writeCartMap(req, resp, syncedMap);
        }
        return items;
    }

    public static BigDecimal calculateTotal(List<CartItem> items) {
        BigDecimal total = BigDecimal.ZERO;
        if (items == null) {
            return total;
        }
        for (CartItem item : items) {
            if (item != null) {
                total = total.add(item.getSubtotal());
            }
        }
        return total;
    }

    private static boolean isSecureRequest(HttpServletRequest req) {
        if (req == null) {
            return false;
        }
        return req.isSecure() || "https".equalsIgnoreCase(req.getHeader("X-Forwarded-Proto"));
    }
}
