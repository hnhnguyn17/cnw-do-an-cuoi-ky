<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<fmt:setLocale value="vi_VN" scope="page"/>
<c:set var="pageTitle" value="Giỏ hàng — Atelier Da" scope="request"/>
<jsp:include page="/WEB-INF/views/layout/header.jsp"/>

<section class="section container">
    <h1 class="section-title storefront-heading">Giỏ hàng của bạn</h1>
    <c:choose>
        <c:when test="${empty cartItems}">
            <div class="panel cart-empty">
                <p>Giỏ hàng đang trống.</p>
                <a href="${pageContext.request.contextPath}/products" class="btn btn-primary">Khám phá bộ sưu tập</a>
            </div>
        </c:when>
        <c:otherwise>
            <div class="cart-layout">
                <ul class="cart-lines panel" aria-label="Sản phẩm trong giỏ">
                    <c:forEach var="item" items="${cartItems}">
                        <li class="cart-line">
                            <div>
                                <h2 class="product-title"><a class="text-link" href="${pageContext.request.contextPath}/product-detail?id=${item.product.id}"><c:out value="${item.product.name}"/></a></h2>
                                <p class="product-spec"><c:out value="${item.product.leatherType}"/> · <c:out value="${item.product.color}"/></p>
                                <p>Đơn giá <fmt:formatNumber value="${item.product.price}" type="currency" currencyCode="VND" maxFractionDigits="0"/></p>
                            </div>
                            <div class="cart-amount">
                                <span>Thành tiền</span>
                                <strong class="price"><fmt:formatNumber value="${item.subtotal}" type="currency" currencyCode="VND" maxFractionDigits="0"/></strong>
                            </div>
                            <form action="${pageContext.request.contextPath}/cart" method="post" class="quantity-form">
                                <input type="hidden" name="action" value="update">
                                <input type="hidden" name="productId" value="${item.product.id}">
                                <label for="quantity-${item.product.id}">Số lượng<span class="visually-hidden"> của <c:out value="${item.product.name}"/></span></label>
                                <input id="quantity-${item.product.id}" type="number" name="quantity" value="${item.quantity}"
                                       min="1" max="${item.product.stock}" required class="form-control quantity-input">
                                <button type="submit" class="btn btn-outline btn-sm">Cập nhật</button>
                            </form>
                            <form action="${pageContext.request.contextPath}/cart" method="post" class="cart-remove">
                                <input type="hidden" name="action" value="remove">
                                <input type="hidden" name="productId" value="${item.product.id}">
                                <button type="submit" class="remove-link">Xóa<span class="visually-hidden"> <c:out value="${item.product.name}"/> khỏi giỏ</span></button>
                            </form>
                        </li>
                    </c:forEach>
                </ul>
                <section class="panel cart-summary" aria-labelledby="cart-total">
                    <h2 id="cart-total">Tổng cộng</h2>
                    <p class="price detail-price"><fmt:formatNumber value="${cartTotal}" type="currency" currencyCode="VND" maxFractionDigits="0"/></p>
                    <a href="${pageContext.request.contextPath}/checkout" class="btn btn-primary">Tiến hành đặt hàng</a>
                    <a href="${pageContext.request.contextPath}/products" class="text-link">Tiếp tục mua sắm</a>
                </section>
            </div>
        </c:otherwise>
    </c:choose>
</section>

<jsp:include page="/WEB-INF/views/layout/footer.jsp"/>
