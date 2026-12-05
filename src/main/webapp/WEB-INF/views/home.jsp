<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<fmt:setLocale value="vi_VN" scope="page"/>
<c:set var="pageTitle" value="Đồ da thủ công — Atelier Da" scope="request"/>
<jsp:include page="/WEB-INF/views/layout/header.jsp"/>

<section class="hero">
    <div class="container hero-grid">
        <div>
            <h1>Đồ da thủ công</h1>
            <p>Khám phá những đôi giày Oxford khâu đế Goodyear, túi xách công sở và ví da khâu tay nguyên tấm.</p>
            <a href="${pageContext.request.contextPath}/products" class="btn btn-light">Khám phá bộ sưu tập</a>
        </div>
        <div class="hero-card">
            <img src="https://images.unsplash.com/photo-1548036328-c9fa89d128fa?auto=format&amp;fit=crop&amp;w=900&amp;q=80"
                 alt="Túi xách da" width="900" height="650" fetchpriority="high">
        </div>
    </div>
</section>

<c:if test="${not empty categories}">
    <section class="section container" aria-labelledby="categories-heading">
        <h2 class="section-title storefront-heading" id="categories-heading">Danh mục sản phẩm</h2>
        <div class="category-grid">
            <c:forEach var="cat" items="${categories}">
                <c:url var="categoryUrl" value="/products">
                    <c:param name="category" value="${cat.slug}"/>
                </c:url>
                <a href="<c:out value='${categoryUrl}'/>" class="category-card">
                    <h3><c:out value="${cat.name}"/></h3>
                    <p><c:out value="${cat.description}"/></p>
                </a>
            </c:forEach>
        </div>
    </section>
</c:if>

<section class="section container featured-section" aria-labelledby="featured-heading">
    <div class="section-header">
        <h2 class="section-title" id="featured-heading">Sản phẩm nổi bật</h2>
        <a href="${pageContext.request.contextPath}/products" class="text-link">Xem tất cả</a>
    </div>
    <c:choose>
        <c:when test="${empty featuredProducts}">
            <p class="panel">Hiện chưa có sản phẩm nổi bật.</p>
        </c:when>
        <c:otherwise>
            <div class="product-grid">
                <c:forEach var="p" items="${featuredProducts}">
                    <%@ include file="layout/product-card.jspf" %>
                </c:forEach>
            </div>
        </c:otherwise>
    </c:choose>
</section>

<jsp:include page="/WEB-INF/views/layout/footer.jsp"/>
