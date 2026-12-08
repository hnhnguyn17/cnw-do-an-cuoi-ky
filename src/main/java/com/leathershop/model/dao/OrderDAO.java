package com.leathershop.model.dao;

import com.leathershop.model.bean.Order;
import com.leathershop.model.bean.OrderItem;
import com.leathershop.pool.CustomConnectionPool;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class OrderDAO {

    /**
     * Tạo đơn hàng trong một Transaction:
     * sắp xếp sản phẩm theo ID để tránh deadlock khi nhiều khách đặt đồng thời,
     * trừ tồn kho nguyên tử (stock >= quantity), lưu đơn hàng và chi tiết đơn hàng.
     */
    public long createOrder(Order order) throws SQLException {
        String insertOrderSql =
                "INSERT INTO orders (user_id, receiver_name, receiver_phone, shipping_address, note, total_amount, status) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?)";
        String updateStockSql =
                "UPDATE products SET stock = stock - ? WHERE id = ? AND stock >= ?";
        String insertItemSql =
                "INSERT INTO order_items (order_id, product_id, product_name, unit_price, quantity) VALUES (?, ?, ?, ?, ?)";

        List<OrderItem> sortedItems = new ArrayList<>(order.getItems());
        sortedItems.sort(Comparator.comparingLong(OrderItem::getProductId));

        Connection conn = null;
        try {
            conn = CustomConnectionPool.getInstance().getConnection();
            conn.setAutoCommit(false);

            long orderId;
            try (PreparedStatement psOrder = conn.prepareStatement(insertOrderSql, Statement.RETURN_GENERATED_KEYS)) {
                psOrder.setLong(1, order.getUserId());
                psOrder.setString(2, order.getReceiverName());
                psOrder.setString(3, order.getReceiverPhone());
                psOrder.setString(4, order.getShippingAddress());
                psOrder.setString(5, order.getNote());
                psOrder.setBigDecimal(6, order.getTotalAmount());
                psOrder.setString(7, Order.STATUS_PENDING);
                psOrder.executeUpdate();
                try (ResultSet keys = psOrder.getGeneratedKeys()) {
                    if (!keys.next()) {
                        throw new SQLException("Không thể lấy ID đơn hàng vừa tạo.");
                    }
                    orderId = keys.getLong(1);
                }
            }

            try (PreparedStatement psStock = conn.prepareStatement(updateStockSql);
                 PreparedStatement psItem = conn.prepareStatement(insertItemSql)) {
                for (OrderItem item : sortedItems) {
                    if (item.getQuantity() <= 0) {
                        throw new SQLException("Số lượng sản phẩm \"" + item.getProductName() + "\" không hợp lệ.");
                    }
                    psStock.setInt(1, item.getQuantity());
                    psStock.setLong(2, item.getProductId());
                    psStock.setInt(3, item.getQuantity());
                    int updated = psStock.executeUpdate();
                    if (updated == 0) {
                        throw new SQLException("Sản phẩm \"" + item.getProductName() + "\" không đủ số lượng tồn kho.");
                    }

                    psItem.setLong(1, orderId);
                    psItem.setLong(2, item.getProductId());
                    psItem.setString(3, item.getProductName());
                    psItem.setBigDecimal(4, item.getUnitPrice());
                    psItem.setInt(5, item.getQuantity());
                    psItem.addBatch();
                }
                psItem.executeBatch();
            }

            conn.commit();
            order.setId(orderId);
            order.setStatus(Order.STATUS_PENDING);
            return orderId;
        } catch (SQLException e) {
            rollbackQuietly(conn);
            throw e;
        } finally {
            resetAndRelease(conn);
        }
    }

    public List<Order> findByUserId(long userId) throws SQLException {
        String sql = "SELECT o.id, o.user_id, u.email AS customer_email, o.receiver_name, o.receiver_phone, " +
                     "o.shipping_address, o.note, o.total_amount, o.status, o.created_at " +
                     "FROM orders o JOIN users u ON o.user_id = u.id WHERE o.user_id = ? ORDER BY o.id DESC";
        return queryOrders(sql, userId);
    }

    public List<Order> findAll() throws SQLException {
        String sql = "SELECT o.id, o.user_id, u.email AS customer_email, o.receiver_name, o.receiver_phone, " +
                     "o.shipping_address, o.note, o.total_amount, o.status, o.created_at " +
                     "FROM orders o JOIN users u ON o.user_id = u.id ORDER BY o.id DESC";
        return queryOrders(sql, null);
    }

    /**
     * Cập nhật trạng thái đơn hàng trong một Transaction:
     * - Khi chuyển sang CANCELLED: hoàn lại tồn kho cho các sản phẩm trong đơn.
     * - Khi mở lại đơn từ CANCELLED sang trạng thái khác: trừ lại tồn kho nguyên tử (rollback nếu không đủ hàng).
     */
    public boolean updateStatus(long orderId, String newStatus) throws SQLException {
        String lockOrderSql = "SELECT status FROM orders WHERE id = ? FOR UPDATE";
        String updateOrderSql = "UPDATE orders SET status = ? WHERE id = ?";
        String restoreStockSql = "UPDATE products SET stock = stock + ? WHERE id = ?";
        String deductStockSql = "UPDATE products SET stock = stock - ? WHERE id = ? AND stock >= ?";

        Connection conn = null;
        try {
            conn = CustomConnectionPool.getInstance().getConnection();
            conn.setAutoCommit(false);

            String currentStatus;
            try (PreparedStatement psLock = conn.prepareStatement(lockOrderSql)) {
                psLock.setLong(1, orderId);
                try (ResultSet rs = psLock.executeQuery()) {
                    if (!rs.next()) {
                        conn.rollback();
                        return false;
                    }
                    currentStatus = rs.getString("status");
                }
            }

            if (newStatus.equals(currentStatus)) {
                conn.commit();
                return true;
            }

            boolean cancelling = !Order.STATUS_CANCELLED.equals(currentStatus) && Order.STATUS_CANCELLED.equals(newStatus);
            boolean reopening = Order.STATUS_CANCELLED.equals(currentStatus) && !Order.STATUS_CANCELLED.equals(newStatus);

            if (cancelling || reopening) {
                List<OrderItem> items = findItemsByOrderIdOrdered(conn, orderId);
                if (cancelling) {
                    try (PreparedStatement psRestore = conn.prepareStatement(restoreStockSql)) {
                        for (OrderItem item : items) {
                            psRestore.setInt(1, item.getQuantity());
                            psRestore.setLong(2, item.getProductId());
                            psRestore.addBatch();
                        }
                        psRestore.executeBatch();
                    }
                } else {
                    try (PreparedStatement psDeduct = conn.prepareStatement(deductStockSql)) {
                        for (OrderItem item : items) {
                            psDeduct.setInt(1, item.getQuantity());
                            psDeduct.setLong(2, item.getProductId());
                            psDeduct.setInt(3, item.getQuantity());
                            if (psDeduct.executeUpdate() == 0) {
                                throw new SQLException(
                                        "Không thể khôi phục đơn #" + orderId + ": sản phẩm \"" + item.getProductName() + "\" không đủ tồn kho."
                                );
                            }
                        }
                    }
                }
            }

            try (PreparedStatement psUpdate = conn.prepareStatement(updateOrderSql)) {
                psUpdate.setString(1, newStatus);
                psUpdate.setLong(2, orderId);
                psUpdate.executeUpdate();
            }

            conn.commit();
            return true;
        } catch (SQLException e) {
            rollbackQuietly(conn);
            throw e;
        } finally {
            resetAndRelease(conn);
        }
    }

    private List<Order> queryOrders(String sql, Long userId) throws SQLException {
        Map<Long, Order> orderMap = new LinkedHashMap<>();
        Connection conn = null;
        try {
            conn = CustomConnectionPool.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                if (userId != null) {
                    ps.setLong(1, userId);
                }
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        Order o = new Order();
                        o.setId(rs.getLong("id"));
                        o.setUserId(rs.getLong("user_id"));
                        o.setCustomerEmail(rs.getString("customer_email"));
                        o.setReceiverName(rs.getString("receiver_name"));
                        o.setReceiverPhone(rs.getString("receiver_phone"));
                        o.setShippingAddress(rs.getString("shipping_address"));
                        o.setNote(rs.getString("note"));
                        o.setTotalAmount(rs.getBigDecimal("total_amount"));
                        o.setStatus(rs.getString("status"));
                        o.setCreatedAt(rs.getTimestamp("created_at"));
                        orderMap.put(o.getId(), o);
                    }
                }
            }

            if (!orderMap.isEmpty()) {
                loadItemsForOrders(conn, orderMap);
            }
        } finally {
            CustomConnectionPool.getInstance().releaseConnection(conn);
        }
        return new ArrayList<>(orderMap.values());
    }

    /**
     * Tải chi tiết cho toàn bộ danh sách đơn hàng bằng 1 câu SQL duy nhất (tránh N+1 query).
     */
    private void loadItemsForOrders(Connection conn, Map<Long, Order> orderMap) throws SQLException {
        StringBuilder placeholders = new StringBuilder();
        int count = orderMap.size();
        for (int i = 0; i < count; i++) {
            if (i > 0) {
                placeholders.append(",");
            }
            placeholders.append("?");
        }

        String sql = "SELECT id, order_id, product_id, product_name, unit_price, quantity " +
                     "FROM order_items WHERE order_id IN (" + placeholders + ") ORDER BY id ASC";

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            int idx = 1;
            for (Long orderId : orderMap.keySet()) {
                ps.setLong(idx++, orderId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    OrderItem item = mapItemRow(rs);
                    Order parent = orderMap.get(item.getOrderId());
                    if (parent != null) {
                        parent.getItems().add(item);
                    }
                }
            }
        }
    }

    private List<OrderItem> findItemsByOrderIdOrdered(Connection conn, long orderId) throws SQLException {
        String sql = "SELECT id, order_id, product_id, product_name, unit_price, quantity " +
                     "FROM order_items WHERE order_id = ? ORDER BY product_id ASC";
        List<OrderItem> items = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, orderId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    items.add(mapItemRow(rs));
                }
            }
        }
        return items;
    }

    private OrderItem mapItemRow(ResultSet rs) throws SQLException {
        OrderItem item = new OrderItem();
        item.setId(rs.getLong("id"));
        item.setOrderId(rs.getLong("order_id"));
        item.setProductId(rs.getLong("product_id"));
        item.setProductName(rs.getString("product_name"));
        item.setUnitPrice(rs.getBigDecimal("unit_price"));
        item.setQuantity(rs.getInt("quantity"));
        return item;
    }

    private void rollbackQuietly(Connection conn) {
        if (conn != null) {
            try {
                conn.rollback();
            } catch (SQLException ignored) {
            }
        }
    }

    private void resetAndRelease(Connection conn) {
        if (conn != null) {
            try {
                conn.setAutoCommit(true);
            } catch (SQLException ignored) {
            }
            CustomConnectionPool.getInstance().releaseConnection(conn);
        }
    }
}
