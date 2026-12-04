<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:set var="pageTitle" value="${product.name} — Atelier Da" scope="request"/>
<jsp:include page="/WEB-INF/views/layout/header.jsp"/>

<section class="section">
    <div class="container">
        <p style="margin-bottom: 18px; color: var(--text-muted); font-size: 0.9rem;">
            <a href="${pageContext.request.contextPath}/products">Sản phẩm</a> /
            <c:out value="${product.categoryName}"/> /
            <strong><c:out value="${product.name}"/></strong>
        </p>

        <div class="panel detail-grid">
            <img src="${product.imageUrl}" alt="<c:out value='${product.name}'/>" class="detail-img">
            <div>
                <div class="product-meta"><c:out value="${product.categoryName}"/></div>
                <h1 class="section-title" style="margin-bottom: 10px;"><c:out value="${product.name}"/></h1>
                <div class="price" style="font-size: 1.6rem; color: var(--cognac); margin-bottom: 18px;">
                    <fmt:formatNumber value="${product.price}" type="number" groupingUsed="true"/> đ
                </div>
                <p style="margin-bottom: 20px; color: var(--text);"><c:out value="${product.description}"/></p>

                <div style="background: var(--surface-warm); padding: 16px; border-radius: 8px; margin-bottom: 22px; font-size: 0.92rem;">
                    <div><strong>Chất liệu da:</strong> <c:out value="${product.leatherType}"/></div>
                    <div><strong>Màu sắc:</strong> <c:out value="${product.color}"/></div>
                    <div><strong>Tình trạng kho:</strong> Còn ${product.stock} sản phẩm</div>
                </div>

                <form action="${pageContext.request.contextPath}/cart" method="post" style="display:flex; gap:12px; align-items:center;">
                    <input type="hidden" name="action" value="add">
                    <input type="hidden" name="productId" value="${product.id}">
                    <input type="number" name="quantity" value="1" min="1" max="${product.stock}" class="form-control" style="width:90px;">
                    <button type="submit" class="btn btn-primary" ${product.stock <= 0 ? 'disabled' : ''}>
                        ${product.stock > 0 ? 'Thêm vào giỏ hàng' : 'Tạm hết hàng'}
                    </button>
                </form>
            </div>
        </div>
    </div>
</section>

<jsp:include page="/WEB-INF/views/layout/footer.jsp"/>
