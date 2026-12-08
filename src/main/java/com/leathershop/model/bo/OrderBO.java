package com.leathershop.model.bo;

import com.leathershop.model.bean.CartItem;
import com.leathershop.model.bean.Order;
import com.leathershop.model.bean.OrderItem;
import com.leathershop.model.dao.OrderDAO;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public class OrderBO {

    private static final Set<String> VALID_STATUSES = Set.of(
            Order.STATUS_PENDING,
            Order.STATUS_CONFIRMED,
            Order.STATUS_SHIPPING,
            Order.STATUS_DELIVERED,
            Order.STATUS_CANCELLED
    );

    private final OrderDAO orderDAO = new OrderDAO();

    public long placeOrder(long userId, String receiverName, String receiverPhone,
                           String shippingAddress, String note, List<CartItem> cartItems) throws SQLException {
        if (userId <= 0) {
            throw new IllegalArgumentException("Phiên đăng nhập không hợp lệ.");
        }
        if (cartItems == null || cartItems.isEmpty()) {
            throw new IllegalArgumentException("Giỏ hàng đang trống.");
        }
        if (receiverName == null || receiverName.isBlank()
                || receiverPhone == null || receiverPhone.isBlank()
                || shippingAddress == null || shippingAddress.isBlank()) {
            throw new IllegalArgumentException("Vui lòng nhập đầy đủ tên người nhận, số điện thoại và địa chỉ giao hàng.");
        }

        String trimmedName = receiverName.trim();
        String trimmedPhone = receiverPhone.trim();
        String trimmedAddress = shippingAddress.trim();
        String trimmedNote = note != null ? note.trim() : "";

        if (trimmedName.length() > 120) {
            throw new IllegalArgumentException("Tên người nhận không được vượt quá 120 ký tự.");
        }
        if (trimmedPhone.length() < 8 || trimmedPhone.length() > 20) {
            throw new IllegalArgumentException("Số điện thoại người nhận không hợp lệ.");
        }
        if (trimmedAddress.length() > 255) {
            throw new IllegalArgumentException("Địa chỉ giao hàng không được vượt quá 255 ký tự.");
        }
        if (trimmedNote.length() > 255) {
            throw new IllegalArgumentException("Ghi chú đơn hàng không được vượt quá 255 ký tự.");
        }

        Order order = new Order();
        order.setUserId(userId);
        order.setReceiverName(trimmedName);
        order.setReceiverPhone(trimmedPhone);
        order.setShippingAddress(trimmedAddress);
        order.setNote(trimmedNote);

        BigDecimal total = BigDecimal.ZERO;
        List<OrderItem> items = new ArrayList<>();
        for (CartItem cartItem : cartItems) {
            if (cartItem == null || cartItem.getProduct() == null || cartItem.getQuantity() <= 0) {
                continue;
            }
            OrderItem item = new OrderItem();
            item.setProductId(cartItem.getProduct().getId());
            item.setProductName(cartItem.getProduct().getName());
            item.setUnitPrice(cartItem.getProduct().getPrice());
            item.setQuantity(cartItem.getQuantity());
            items.add(item);
            total = total.add(cartItem.getSubtotal());
        }

        if (items.isEmpty()) {
            throw new IllegalArgumentException("Không có sản phẩm hợp lệ trong giỏ hàng.");
        }

        order.setItems(items);
        order.setTotalAmount(total);

        return orderDAO.createOrder(order);
    }

    public List<Order> getOrdersByUser(long userId) throws SQLException {
        return orderDAO.findByUserId(userId);
    }

    public List<Order> getAllOrders() throws SQLException {
        return orderDAO.findAll();
    }

    public void updateOrderStatus(long orderId, String status) throws SQLException {
        if (orderId <= 0) {
            throw new IllegalArgumentException("Mã đơn hàng không hợp lệ.");
        }
        if (status == null || !VALID_STATUSES.contains(status)) {
            throw new IllegalArgumentException("Trạng thái đơn hàng không hợp lệ.");
        }
        boolean updated = orderDAO.updateStatus(orderId, status);
        if (!updated) {
            throw new IllegalArgumentException("Không tìm thấy đơn hàng #" + orderId + ".");
        }
    }
}
