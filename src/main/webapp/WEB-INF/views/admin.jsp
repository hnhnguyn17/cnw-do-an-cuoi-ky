<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<fmt:setLocale value="vi_VN" scope="page"/>
<c:set var="pageTitle" value="Quản trị cửa hàng — Atelier Da" scope="request"/>
<jsp:include page="/WEB-INF/views/layout/header.jsp"/>

<section class="container section">
    <h1 class="section-title storefront-heading">Quản trị cửa hàng</h1>
    <c:if test="${param.updated == '1' and empty requestScope.error}"><p class="alert alert-success" role="status">Đã lưu thay đổi.</p></c:if>
    <c:if test="${not empty requestScope.error}">
        <p role="alert" class="alert alert-error"><c:out value="${requestScope.error}"/></p>
    </c:if>
    <div class="admin-sections">
        <section class="panel purchase-panel">
            <h2>Thêm sản phẩm</h2>
            <c:set var="editMode" value="${false}"/>
            <c:set var="retryForm" value="${not empty requestScope.error and param.action == 'createProduct'}"/>
            <%@ include file="layout/admin-product-form.jspf" %>
        </section>
        <section class="panel purchase-panel">
            <h2>Danh sách sản phẩm</h2>
            <c:if test="${empty products}"><p>Chưa có sản phẩm.</p></c:if>
            <c:forEach var="p" items="${products}">
                <c:set var="editMode" value="${true}"/>
                <c:set var="retryForm" value="${not empty requestScope.error and param.action == 'updateProduct' and param.productId == p.id.toString()}"/>
                <details class="admin-product" ${retryForm ? 'open' : ''}>
                    <summary><strong><c:out value="${p.name}"/></strong> · <c:out value="${p.categoryName}"/> · <fmt:formatNumber value="${p.price}" type="currency" currencyCode="VND" maxFractionDigits="0"/> · Tồn <c:out value="${p.stock}"/></summary>
                    <%@ include file="layout/admin-product-form.jspf" %>
                    <form action="${pageContext.request.contextPath}/admin" method="post" class="delete-product">
                        <input type="hidden" name="action" value="deleteProduct">
                        <input type="hidden" name="productId" value="${p.id}">
                        <button class="btn btn-danger" type="submit">Xóa sản phẩm<span class="visually-hidden"> <c:out value="${p.name}"/></span></button>
                    </form>
                </details>
            </c:forEach>
        </section>
        <section class="panel purchase-panel">
            <h2>Quản lý đơn hàng</h2>
            <c:if test="${empty orders}"><p>Chưa có đơn hàng.</p></c:if>
            <c:forEach var="o" items="${orders}">
                <div class="admin-order">
                    <div><h3>Đơn #<c:out value="${o.id}"/></h3>
                        <p><c:out value="${o.receiverName}"/> · <c:out value="${o.receiverPhone}"/></p>
                        <p><c:out value="${o.customerEmail}"/></p><strong><fmt:formatNumber value="${o.totalAmount}" type="currency" currencyCode="VND" maxFractionDigits="0"/></strong>
                    </div>
                    <form method="post" action="${pageContext.request.contextPath}/admin" class="quantity-form">
                        <input type="hidden" name="action" value="updateOrderStatus">
                        <input type="hidden" name="orderId" value="${o.id}">
                        <label for="status-${o.id}">Trạng thái <span class="visually-hidden">đơn <c:out value="${o.id}"/></span></label>
                        <select name="status" id="status-${o.id}" class="form-control">
                            <option value="PENDING" ${o.status == 'PENDING' ? 'selected' : ''}>Chờ xác nhận</option>
                            <option value="CONFIRMED" ${o.status == 'CONFIRMED' ? 'selected' : ''}>Đã xác nhận</option>
                            <option value="SHIPPING" ${o.status == 'SHIPPING' ? 'selected' : ''}>Đang giao</option>
                            <option value="DELIVERED" ${o.status == 'DELIVERED' ? 'selected' : ''}>Đã giao</option>
                            <option value="CANCELLED" ${o.status == 'CANCELLED' ? 'selected' : ''}>Đã hủy</option>
                        </select>
                        <button class="btn btn-outline" type="submit">Lưu trạng thái</button>
                    </form>
                </div>
            </c:forEach>
        </section>
        <section class="panel purchase-panel">
            <h2>Connection pool</h2>
            <p>Node <c:out value="${instanceId}"/></p>
            <dl class="product-facts">
                <dt>Đang dùng</dt><dd><c:out value="${poolStats.activeConnections}"/></dd>
                <dt>Đang rảnh</dt><dd><c:out value="${poolStats.idleConnections}"/></dd>
                <dt>Tối đa</dt><dd><c:out value="${poolStats.maxPoolSize}"/></dd>
            </dl>
        </section>
    </div>
</section>

<jsp:include page="/WEB-INF/views/layout/footer.jsp"/>
