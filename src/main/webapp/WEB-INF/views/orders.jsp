<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<fmt:setLocale value="vi_VN" scope="page"/>
<c:set var="pageTitle" value="Đơn hàng của tôi — Atelier Da" scope="request"/>
<jsp:include page="/WEB-INF/views/layout/header.jsp"/>

<section class="container section">
    <h1 class="section-title storefront-heading">Đơn hàng của tôi</h1>
    <c:if test="${param.success == '1'}">
        <p class="alert alert-success" role="status">Đặt hàng thành công.</p>
    </c:if>
    <c:choose>
        <c:when test="${empty orders}">
            <div class="panel cart-empty"><p>Bạn chưa có đơn hàng nào.</p><a class="btn btn-primary" href="${pageContext.request.contextPath}/products">Xem bộ sưu tập</a></div>
        </c:when>
        <c:otherwise>
            <div class="order-list">
                <c:forEach var="order" items="${orders}">
                    <article class="panel purchase-panel">
                        <div class="order-heading">
                            <h2>Đơn hàng #<c:out value="${order.id}"/></h2>
                            <span class="status-badge"><c:choose>
                                <c:when test="${order.status == 'PENDING'}">Chờ xác nhận</c:when>
                                <c:when test="${order.status == 'CONFIRMED'}">Đã xác nhận</c:when>
                                <c:when test="${order.status == 'SHIPPING'}">Đang giao</c:when>
                                <c:when test="${order.status == 'DELIVERED'}">Đã giao</c:when>
                                <c:when test="${order.status == 'CANCELLED'}">Đã hủy</c:when>
                                <c:otherwise><c:out value="${order.status}"/></c:otherwise>
                            </c:choose></span>
                        </div>
                        <p><fmt:formatDate value="${order.createdAt}" pattern="dd/MM/yyyy HH:mm" timeZone="Asia/Ho_Chi_Minh"/></p>
                        <p><c:out value="${order.receiverName}"/> · <c:out value="${order.receiverPhone}"/><br><c:out value="${order.shippingAddress}"/></p>
                        <c:if test="${not empty order.note}"><p>Ghi chú: <c:out value="${order.note}"/></p></c:if>
                        <ul class="receipt-lines">
                            <c:forEach var="item" items="${order.items}">
                                <li><span><c:out value="${item.productName}"/> × <c:out value="${item.quantity}"/></span><strong><fmt:formatNumber value="${item.subtotal}" type="currency" currencyCode="VND" maxFractionDigits="0"/></strong></li>
                            </c:forEach>
                        </ul>
                        <p class="receipt-total">Tổng tiền <strong><fmt:formatNumber value="${order.totalAmount}" type="currency" currencyCode="VND" maxFractionDigits="0"/></strong></p>
                    </article>
                </c:forEach>
            </div>
        </c:otherwise>
    </c:choose>
</section>

<jsp:include page="/WEB-INF/views/layout/footer.jsp"/>
