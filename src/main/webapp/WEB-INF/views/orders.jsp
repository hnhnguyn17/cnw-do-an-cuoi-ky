<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:set var="pageTitle" value="Đơn hàng của tôi — Atelier Da" scope="request"/>
<jsp:include page="/WEB-INF/views/layout/header.jsp"/>

<section class="section">
    <div class="container">
        <h1 class="section-title" style="margin-bottom: 22px;">Lịch Sử Đơn Hàng</h1>

        <c:if test="${param.success == '1'}">
            <div class="alert alert-success">Đặt hàng thành công! Cảm ơn bạn đã tin tưởng Atelier Da.</div>
        </c:if>

        <c:choose>
            <c:when test="${empty orders}">
                <div class="panel">Bạn chưa có đơn hàng nào.</div>
            </c:when>
            <c:otherwise>
                <c:forEach var="order" items="${orders}">
                    <div class="panel" style="margin-bottom: 18px;">
                        <div style="display:flex; justify-content:space-between; align-items:center; flex-wrap:wrap; gap:10px; margin-bottom:12px;">
                            <div>
                                <strong>Đơn hàng #${order.id}</strong>
                                <span style="color:var(--text-muted); font-size:0.86rem; margin-left:10px;">
                                    <fmt:formatDate value="${order.createdAt}" pattern="dd/MM/yyyy HH:mm"/>
                                </span>
                            </div>
                            <span class="status-badge"><c:out value="${order.status}"/></span>
                        </div>
                        <p style="font-size:0.9rem; color:var(--text-muted); margin-bottom:10px;">
                            Người nhận: <c:out value="${order.receiverName}"/> — <c:out value="${order.receiverPhone}"/> |
                            Địa chỉ: <c:out value="${order.shippingAddress}"/>
                        </p>
                        <ul style="padding-left:18px; font-size:0.92rem; margin-bottom:10px;">
                            <c:forEach var="item" items="${order.items}">
                                <li>
                                    <c:out value="${item.productName}"/> x ${item.quantity}
                                    (<fmt:formatNumber value="${item.subtotal}" type="number" groupingUsed="true"/> đ)
                                </li>
                            </c:forEach>
                        </ul>
                        <div style="text-align:right; font-weight:700; color:var(--cognac);">
                            Tổng tiền: <fmt:formatNumber value="${order.totalAmount}" type="number" groupingUsed="true"/> đ
                        </div>
                    </div>
                </c:forEach>
            </c:otherwise>
        </c:choose>
    </div>
</section>

<jsp:include page="/WEB-INF/views/layout/footer.jsp"/>
