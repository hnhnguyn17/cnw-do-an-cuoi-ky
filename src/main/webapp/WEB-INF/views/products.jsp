<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:set var="pageTitle" value="Sản phẩm đồ da — Atelier Da" scope="request"/>
<jsp:include page="/WEB-INF/views/layout/header.jsp"/>

<section class="section">
    <div class="container">
        <div class="section-header">
            <div>
                <h1 class="section-title">Bộ Sưu Tập Đồ Da</h1>
                <p class="section-sub">Tìm kiếm và lọc sản phẩm theo danh mục, chất liệu da hoặc mức giá</p>
            </div>
        </div>

        <form action="${pageContext.request.contextPath}/products" method="get" class="filter-bar">
            <input type="text" name="q" value="<c:out value='${keyword}'/>" placeholder="Tìm tên sản phẩm, loại da, màu sắc..." class="form-control" style="flex:1; min-width:220px;">
            <select name="category" class="form-control">
                <option value="">Tất cả danh mục</option>
                <c:forEach var="cat" items="${categories}">
                    <option value="${cat.slug}" ${selectedCategory == cat.slug ? 'selected' : ''}>
                        <c:out value="${cat.name}"/>
                    </option>
                </c:forEach>
            </select>
            <select name="sort" class="form-control">
                <option value="">Nổi bật nhất</option>
                <option value="price_asc" ${sort == 'price_asc' ? 'selected' : ''}>Giá tăng dần</option>
                <option value="price_desc" ${sort == 'price_desc' ? 'selected' : ''}>Giá giảm dần</option>
            </select>
            <button type="submit" class="btn btn-primary">Lọc sản phẩm</button>
        </form>

        <c:choose>
            <c:when test="${empty products}">
                <div class="panel">Không tìm thấy sản phẩm phù hợp với điều kiện lọc.</div>
            </c:when>
            <c:otherwise>
                <div class="product-grid">
                    <c:forEach var="p" items="${products}">
                        <div class="product-card">
                            <a href="${pageContext.request.contextPath}/product-detail?id=${p.id}">
                                <img src="${p.imageUrl}" alt="<c:out value='${p.name}'/>" class="product-img">
                            </a>
                            <div class="product-body">
                                <div class="product-meta"><c:out value="${p.categoryName}"/> • <c:out value="${p.color}"/></div>
                                <a href="${pageContext.request.contextPath}/product-detail?id=${p.id}" class="product-title">
                                    <c:out value="${p.name}"/>
                                </a>
                                <div class="product-spec"><c:out value="${p.leatherType}"/> • Còn ${p.stock}</div>
                                <div class="product-footer">
                                    <span class="price"><fmt:formatNumber value="${p.price}" type="number" groupingUsed="true"/> đ</span>
                                    <form action="${pageContext.request.contextPath}/cart" method="post">
                                        <input type="hidden" name="action" value="add">
                                        <input type="hidden" name="productId" value="${p.id}">
                                        <button type="submit" class="btn btn-primary btn-sm" ${p.stock <= 0 ? 'disabled' : ''}>
                                            ${p.stock > 0 ? 'Thêm giỏ' : 'Hết hàng'}
                                        </button>
                                    </form>
                                </div>
                            </div>
                        </div>
                    </c:forEach>
                </div>
            </c:otherwise>
        </c:choose>
    </div>
</section>

<jsp:include page="/WEB-INF/views/layout/footer.jsp"/>
