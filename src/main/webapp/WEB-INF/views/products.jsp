<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<fmt:setLocale value="vi_VN" scope="page"/>
<c:set var="pageTitle" value="Bộ sưu tập đồ da — Atelier Da" scope="request"/>
<jsp:include page="/WEB-INF/views/layout/header.jsp"/>

<section class="section container">
    <h1 class="section-title storefront-heading">Bộ sưu tập đồ da</h1>
    <form action="${pageContext.request.contextPath}/products" method="get" class="filter-bar catalog-filters" role="search" aria-label="Tìm và lọc sản phẩm">
        <div class="filter-field search-field">
            <label for="catalog-q">Từ khóa</label>
            <input id="catalog-q" type="search" name="q" class="form-control" placeholder="Tên, loại da, màu sắc…"
                   value="<c:out value='${keyword}'/>">
        </div>
        <div class="filter-field">
            <label for="category">Danh mục</label>
            <select id="category" name="category" class="form-control">
                <option value="">Tất cả danh mục</option>
                <c:forEach var="cat" items="${categories}">
                    <option value="<c:out value='${cat.slug}'/>" ${selectedCategory == cat.slug ? 'selected' : ''}><c:out value="${cat.name}"/></option>
                </c:forEach>
            </select>
        </div>
        <div class="filter-field">
            <label for="sort">Sắp xếp</label>
            <select id="sort" name="sort" class="form-control">
                <option value="">Nổi bật nhất</option>
                <option value="price_asc" ${sort == 'price_asc' ? 'selected' : ''}>Giá tăng dần</option>
                <option value="price_desc" ${sort == 'price_desc' ? 'selected' : ''}>Giá giảm dần</option>
            </select>
        </div>
        <button type="submit" class="btn btn-primary">Lọc sản phẩm</button>
        <c:if test="${not empty selectedCategory or not empty keyword or not empty sort}">
            <a href="${pageContext.request.contextPath}/products" class="text-link">Xóa bộ lọc</a>
        </c:if>
    </form>
    <c:choose>
        <c:when test="${empty products}">
            <p class="panel">Chưa tìm thấy sản phẩm. Hãy thử từ khóa hoặc danh mục khác.</p>
        </c:when>
        <c:otherwise>
            <section aria-labelledby="results-heading">
                <h2 id="results-heading" class="visually-hidden">Kết quả tìm kiếm</h2>
                <div class="product-grid">
                    <c:forEach var="p" items="${products}">
                        <%@ include file="layout/product-card.jspf" %>
                    </c:forEach>
                </div>
            </section>
        </c:otherwise>
    </c:choose>
</section>

<jsp:include page="/WEB-INF/views/layout/footer.jsp"/>
