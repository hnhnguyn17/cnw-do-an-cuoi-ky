<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:set var="pageTitle" value="Thanh toán — Atelier Da" scope="request"/>
<jsp:include page="/WEB-INF/views/layout/header.jsp"/>

<section class="section">
    <div class="container">
        <h1 class="section-title" style="margin-bottom: 22px;">Xác Nhận Đặt Hàng</h1>

        <c:if test="${not empty error}">
            <div class="alert alert-error"><c:out value="${error}"/></div>
        </c:if>

        <div class="detail-grid">
            <div class="panel">
                <h2 style="font-family:'Playfair Display', serif; margin-bottom:16px;">Thông Tin Giao Hàng</h2>
                <form action="${pageContext.request.contextPath}/checkout" method="post">
                    <div class="form-group">
                        <label for="receiverName">Họ tên người nhận</label>
                        <input id="receiverName" type="text" name="receiverName" required class="form-control" value="<c:out value='${user.fullName}'/>">
                    </div>
                    <div class="form-group">
                        <label for="receiverPhone">Số điện thoại</label>
                        <input id="receiverPhone" type="text" name="receiverPhone" required class="form-control" value="<c:out value='${user.phone}'/>">
                    </div>
                    <div class="form-group">
                        <label for="shippingAddress">Địa chỉ nhận hàng</label>
                        <input id="shippingAddress" type="text" name="shippingAddress" required class="form-control" value="<c:out value='${user.address}'/>">
                    </div>
                    <div class="form-group">
                        <label for="note">Ghi chú đơn hàng</label>
                        <textarea id="note" name="note" rows="3" class="form-control" placeholder="Ví dụ: Giao giờ hành chính, gói quà..."></textarea>
                    </div>
                    <button type="submit" class="btn btn-primary" style="width:100%;">Đặt hàng ngay (COD)</button>
                </form>
            </div>

            <div class="panel">
                <h2 style="font-family:'Playfair Display', serif; margin-bottom:16px;">Tóm Tắt Đơn Hàng</h2>
                <c:forEach var="item" items="${cartItems}">
                    <div style="display:flex; justify-content:space-between; padding:10px 0; border-bottom:1px solid var(--border); font-size:0.93rem;">
                        <div>
                            <strong><c:out value="${item.product.name}"/></strong>
                            <div style="color:var(--text-muted); font-size:0.82rem;">Số lượng: ${item.quantity}</div>
                        </div>
                        <span><fmt:formatNumber value="${item.subtotal}" type="number" groupingUsed="true"/> đ</span>
                    </div>
                </c:forEach>
                <div style="display:flex; justify-content:space-between; padding-top:16px; font-size:1.15rem;">
                    <strong>Tổng thanh toán</strong>
                    <strong style="color:var(--cognac);"><fmt:formatNumber value="${cartTotal}" type="number" groupingUsed="true"/> đ</strong>
                </div>
            </div>
        </div>
    </div>
</section>

<jsp:include page="/WEB-INF/views/layout/footer.jsp"/>
