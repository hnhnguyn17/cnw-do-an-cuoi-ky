<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<fmt:setLocale value="vi_VN" scope="page"/>
<c:set var="pageTitle" value="${product.name} — Atelier Da" scope="request"/>
<jsp:include page="/WEB-INF/views/layout/header.jsp"/>

<section class="section container">
    <a href="${pageContext.request.contextPath}/products" class="text-link back-link">Trở về bộ sưu tập</a>
    <div class="panel detail-grid product-detail">
        <div class="detail-photo">
            <c:choose>
                <c:when test="${not empty product.imageUrl}">
                    <img src="<c:out value='${product.imageUrl}'/>" alt="<c:out value='${product.name}'/>" class="detail-img" width="700" height="560">
                </c:when>
                <c:otherwise><p>Chưa có ảnh sản phẩm.</p></c:otherwise>
            </c:choose>
        </div>
        <div class="detail-copy">
            <p class="product-meta"><c:out value="${product.categoryName}"/></p>
            <h1 class="section-title"><c:out value="${product.name}"/></h1>
            <p class="price detail-price"><fmt:formatNumber value="${product.price}" type="currency" currencyCode="VND" maxFractionDigits="0"/></p>
            <p><c:out value="${product.description}"/></p>
            <dl class="product-facts">
                <dt>Chất liệu</dt><dd><c:out value="${product.leatherType}"/></dd>
                <dt>Màu sắc</dt><dd><c:out value="${product.color}"/></dd>
                <dt>Tồn kho</dt><dd><c:out value="${product.stock}"/> sản phẩm</dd>
            </dl>
            <c:choose>
                <c:when test="${product.stock > 0}">
                    <form action="${pageContext.request.contextPath}/cart" method="post" class="quantity-form">
                        <input type="hidden" name="action" value="add">
                        <input type="hidden" name="productId" value="${product.id}">
                        <label for="quantity">Số lượng</label>
                        <input id="quantity" type="number" name="quantity" value="1" min="1" max="${product.stock}"
                               required class="form-control quantity-input">
                        <button type="submit" class="btn btn-primary">Thêm vào giỏ</button>
                    </form>
                </c:when>
                <c:otherwise><p class="status-badge">Tạm hết hàng</p></c:otherwise>
            </c:choose>
        </div>
    </div>
</section>

<jsp:include page="/WEB-INF/views/layout/footer.jsp"/>
