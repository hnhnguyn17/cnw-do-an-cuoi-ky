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
import java.util.List;

public class OrderDAO {

    /**
     * Tạo đơn hàng trong một Transaction: kiểm tra & trừ tồn kho, lưu đơn hàng và chi tiết đơn hàng.
     */
    public long createOrder(Order order) throws SQLException {
        String insertOrderSql =
                "INSERT INTO orders (user_id, receiver_name, receiver_phone, shipping_address, note, total_amount, status) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?)";
        String updateStockSql =
                "UPDATE products SET stock = stock - ? WHERE id = ? AND stock >= ?";
        String insertItemSql =
                "INSERT INTO order_items (order_id, product_id, product_name, unit_price, quantity) VALUES (?, ?, ?, ?, ?)";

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
                psOrder.setString(7, "PENDING");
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
                for (OrderItem item : order.getItems()) {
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
            return orderId;
        } catch (SQLException e) {
            if (conn != null) {
                try {
                    conn.rollback();
                } catch (SQLException ignored) {
                }
            }
            throw e;
        } finally {
            if (conn != null) {
                try {
                    conn.setAutoCommit(true);
                } catch (SQLException ignored) {
                }
                CustomConnectionPool.getInstance().releaseConnection(conn);
            }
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

    public void updateStatus(long orderId, String status) throws SQLException {
        String sql = "UPDATE orders SET status = ? WHERE id = ?";
        Connection conn = null;
        try {
            conn = CustomConnectionPool.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, status);
                ps.setLong(2, orderId);
                ps.executeUpdate();
            }
        } finally {
            CustomConnectionPool.getInstance().releaseConnection(conn);
        }
    }

    private List<Order> queryOrders(String sql, Long userId) throws SQLException {
        List<Order> orders = new ArrayList<>();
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
                        o.setItems(findItemsByOrderId(conn, o.getId()));
                        orders.add(o);
                    }
                }
            }
        } finally {
            CustomConnectionPool.getInstance().releaseConnection(conn);
        }
        return orders;
    }

    private List<OrderItem> findItemsByOrderId(Connection conn, long orderId) throws SQLException {
        String sql = "SELECT id, order_id, product_id, product_name, unit_price, quantity FROM order_items WHERE order_id = ?";
        List<OrderItem> items = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, orderId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    OrderItem item = new OrderItem();
                    item.setId(rs.getLong("id"));
                    item.setOrderId(rs.getLong("order_id"));
                    item.setProductId(rs.getLong("product_id"));
                    item.setProductName(rs.getString("product_name"));
                    item.setUnitPrice(rs.getBigDecimal("unit_price"));
                    item.setQuantity(rs.getInt("quantity"));
                    items.add(item);
                }
            }
        }
        return items;
    }
}
