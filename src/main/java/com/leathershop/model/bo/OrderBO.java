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
            "PENDING", "CONFIRMED", "SHIPPING", "DELIVERED", "CANCELLED"
    );

    private final OrderDAO orderDAO = new OrderDAO();

    public long placeOrder(long userId, String receiverName, String receiverPhone,
                          String shippingAddress, String note, List<CartItem> cartItems) throws SQLException {
        if (cartItems == null || cartItems.isEmpty()) {
            throw new IllegalArgumentException("Giỏ hàng đang trống.");
        }
        if (receiverName == null || receiverName.isBlank()
                || receiverPhone == null || receiverPhone.isBlank()
                || shippingAddress == null || shippingAddress.isBlank()) {
            throw new IllegalArgumentException("Vui lòng nhập đầy đủ tên người nhận, số điện thoại và địa chỉ giao hàng.");
        }

        Order order = new Order();
        order.setUserId(userId);
        order.setReceiverName(receiverName.trim());
        order.setReceiverPhone(receiverPhone.trim());
        order.setShippingAddress(shippingAddress.trim());
        order.setNote(note != null ? note.trim() : "");

        BigDecimal total = BigDecimal.ZERO;
        List<OrderItem> items = new ArrayList<>();
        for (CartItem cartItem : cartItems) {
            OrderItem item = new OrderItem();
            item.setProductId(cartItem.getProduct().getId());
            item.setProductName(cartItem.getProduct().getName());
            item.setUnitPrice(cartItem.getProduct().getPrice());
            item.setQuantity(cartItem.getQuantity());
            items.add(item);
            total = total.add(cartItem.getSubtotal());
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
        if (status == null || !VALID_STATUSES.contains(status)) {
            throw new IllegalArgumentException("Trạng thái đơn hàng không hợp lệ.");
        }
        orderDAO.updateStatus(orderId, status);
    }
}
