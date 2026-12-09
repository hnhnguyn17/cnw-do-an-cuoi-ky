<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<fmt:setLocale value="vi_VN" scope="page"/>
<c:set var="pageTitle" value="Thanh toán — Atelier Da" scope="request"/>
<jsp:include page="/WEB-INF/views/layout/header.jsp"/>

<section class="container section">
    <h1 class="section-title storefront-heading">Thanh toán khi nhận hàng</h1>
    <c:if test="${not empty requestScope.error}">
        <p role="alert" class="alert alert-error"><c:out value="${requestScope.error}"/></p>
    </c:if>
    <div class="purchase-layout">
        <form method="post" action="${pageContext.request.contextPath}/checkout" class="panel purchase-panel">
            <h2>Thông tin giao hàng</h2>
            <label>Họ tên người nhận
                <input class="form-control" name="receiverName" autocomplete="shipping name" maxlength="120" required
                       value="<c:out value='${user.fullName}'/>">
            </label>
            <label>Số điện thoại
                <input class="form-control" name="receiverPhone" type="tel" autocomplete="shipping tel" minlength="8" maxlength="20" required
                       value="<c:out value='${user.phone}'/>">
            </label>
            <label>Địa chỉ giao hàng
                <textarea class="form-control" name="shippingAddress" autocomplete="shipping street-address" maxlength="255" rows="2" required><c:out value="${user.address}"/></textarea>
            </label>
            <label>Ghi chú (tùy chọn)
                <textarea class="form-control" name="note" maxlength="255" rows="2"><c:if test="${not empty requestScope.error}"><c:out value="${param.note}"/></c:if></textarea>
            </label>
            <button class="btn btn-primary" type="submit">Đặt hàng (COD)</button>
        </form>
        <section class="panel purchase-panel">
            <h2>Đơn hàng của bạn</h2>
            <ul class="receipt-lines">
                <c:forEach var="item" items="${cartItems}">
                    <li><span><c:out value="${item.product.name}"/> × <c:out value="${item.quantity}"/></span><strong><fmt:formatNumber value="${item.subtotal}" type="currency" currencyCode="VND" maxFractionDigits="0"/></strong></li>
                </c:forEach>
            </ul>
            <p class="receipt-total">Tổng thanh toán <strong><fmt:formatNumber value="${cartTotal}" type="currency" currencyCode="VND" maxFractionDigits="0"/></strong></p>
            <a class="text-link" href="${pageContext.request.contextPath}/cart">Chỉnh sửa giỏ hàng</a>
        </section>
    </div>
</section>

<jsp:include page="/WEB-INF/views/layout/footer.jsp"/>
