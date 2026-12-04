<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:set var="pageTitle" value="Atelier Da — Đồ Da Thủ Công Cao Cấp" scope="request"/>
<jsp:include page="/WEB-INF/views/layout/header.jsp"/>

<section class="hero">
    <div class="container hero-grid">
        <div>
            <h1>Nghệ Thuật Chế Tác Đồ Da Thủ Công</h1>
            <p>
                Từ những đôi giày Oxford khâu đế Goodyear tỉ mỉ đến túi xách công sở và ví da khâu tay nguyên tấm.
                Mỗi sản phẩm tại Atelier Da đều được chọn lọc từ da bò thật nhập khẩu, bền bỉ theo năm tháng.
            </p>
            <div style="display:flex; gap:12px; flex-wrap:wrap;">
                <a href="${pageContext.request.contextPath}/products" class="btn btn-light">Khám phá bộ sưu tập</a>
                <a href="${pageContext.request.contextPath}/products?category=tui-xach-da" class="btn btn-outline" style="color:#FBF8F3; border-color:rgba(255,255,255,0.4);">Túi xách da thật</a>
            </div>
        </div>
        <div class="hero-card">
            <img src="https://images.unsplash.com/photo-1548036328-c9fa89d128fa?auto=format&fit=crop&w=900&q=80" alt="Đồ da thủ công Atelier Da">
        </div>
    </div>
</section>

<section class="section">
    <div class="container">
        <div class="section-header">
            <div>
                <h2 class="section-title">Danh Mục Sản Phẩm</h2>
                <p class="section-sub">Lựa chọn dòng sản phẩm phù hợp với phong cách của bạn</p>
            </div>
        </div>
        <div class="category-grid">
            <c:forEach var="cat" items="${categories}">
                <a href="${pageContext.request.contextPath}/products?category=${cat.slug}" class="category-card">
                    <h3><c:out value="${cat.name}"/></h3>
                    <p><c:out value="${cat.description}"/></p>
                </a>
            </c:forEach>
        </div>
    </div>
</section>

<section class="section" style="padding-top: 12px;">
    <div class="container">
        <div class="section-header">
            <div>
                <h2 class="section-title">Sản Phẩm Nổi Bật</h2>
                <p class="section-sub">Những thiết kế được yêu thích nhất tại Atelier Da</p>
            </div>
            <a href="${pageContext.request.contextPath}/products" class="btn btn-outline btn-sm">Xem tất cả</a>
        </div>
        <div class="product-grid">
            <c:forEach var="p" items="${featuredProducts}">
                <div class="product-card">
                    <a href="${pageContext.request.contextPath}/product-detail?id=${p.id}">
                        <img src="${p.imageUrl}" alt="<c:out value='${p.name}'/>" class="product-img">
                    </a>
                    <div class="product-body">
                        <div class="product-meta"><c:out value="${p.categoryName}"/> • <c:out value="${p.color}"/></div>
                        <a href="${pageContext.request.contextPath}/product-detail?id=${p.id}" class="product-title">
                            <c:out value="${p.name}"/>
                        </a>
                        <div class="product-spec"><c:out value="${p.leatherType}"/></div>
                        <div class="product-footer">
                            <span class="price"><fmt:formatNumber value="${p.price}" type="number" groupingUsed="true"/> đ</span>
                            <form action="${pageContext.request.contextPath}/cart" method="post">
                                <input type="hidden" name="action" value="add">
                                <input type="hidden" name="productId" value="${p.id}">
                                <button type="submit" class="btn btn-primary btn-sm">Thêm giỏ</button>
                            </form>
                        </div>
                    </div>
                </div>
            </c:forEach>
        </div>
    </div>
</section>

<jsp:include page="/WEB-INF/views/layout/footer.jsp"/>
