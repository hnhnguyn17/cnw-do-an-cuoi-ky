<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:set var="pageTitle" value="Giỏ hàng — Atelier Da" scope="request"/>
<jsp:include page="/WEB-INF/views/layout/header.jsp"/>

<section class="section">
    <div class="container">
        <h1 class="section-title" style="margin-bottom: 22px;">Giỏ Hàng Của Bạn</h1>

        <c:choose>
            <c:when test="${empty cartItems}">
                <div class="panel">
                    <p style="margin-bottom: 16px;">Giỏ hàng của bạn hiện đang trống.</p>
                    <a href="${pageContext.request.contextPath}/products" class="btn btn-primary">Tiếp tục mua sắm</a>
                </div>
            </c:when>
            <c:otherwise>
                <div class="panel table-wrap">
                    <table>
                        <thead>
                        <tr>
                            <th>Sản phẩm</th>
                            <th>Đơn giá</th>
                            <th>Số lượng</th>
                            <th>Thành tiền</th>
                            <th>Thao tác</th>
                        </tr>
                        </thead>
                        <tbody>
                        <c:forEach var="item" items="${cartItems}">
                            <tr>
                                <td>
                                    <a href="${pageContext.request.contextPath}/product-detail?id=${item.product.id}" style="font-weight:600;">
                                        <c:out value="${item.product.name}"/>
                                    </a>
                                    <div style="font-size:0.82rem; color:var(--text-muted);">
                                        <c:out value="${item.product.leatherType}"/> • <c:out value="${item.product.color}"/>
                                    </div>
                                </td>
                                <td><fmt:formatNumber value="${item.product.price}" type="number" groupingUsed="true"/> đ</td>
                                <td>
                                    <form action="${pageContext.request.contextPath}/cart" method="post" style="display:flex; gap:6px; align-items:center;">
                                        <input type="hidden" name="action" value="update">
                                        <input type="hidden" name="productId" value="${item.product.id}">
                                        <input type="number" name="quantity" value="${item.quantity}" min="1" max="${item.product.stock}" class="form-control" style="width:74px; padding:6px 10px;">
                                        <button type="submit" class="btn btn-outline btn-sm">Cập nhật</button>
                                    </form>
                                </td>
                                <td><strong><fmt:formatNumber value="${item.subtotal}" type="number" groupingUsed="true"/> đ</strong></td>
                                <td>
                                    <form action="${pageContext.request.contextPath}/cart" method="post">
                                        <input type="hidden" name="action" value="remove">
                                        <input type="hidden" name="productId" value="${item.product.id}">
                                        <button type="submit" class="btn btn-danger">Xóa</button>
                                    </form>
                                </td>
                            </tr>
                        </c:forEach>
                        </tbody>
                    </table>

                    <div style="display:flex; justify-content:space-between; align-items:center; margin-top:24px; flex-wrap:wrap; gap:14px;">
                        <a href="${pageContext.request.contextPath}/products" class="btn btn-outline">Tiếp tục chọn hàng</a>
                        <div style="display:flex; align-items:center; gap:20px;">
                            <div style="font-size:1.15rem;">
                                Tổng cộng: <strong style="color:var(--cognac); font-size:1.3rem;">
                                    <fmt:formatNumber value="${cartTotal}" type="number" groupingUsed="true"/> đ
                                </strong>
                            </div>
                            <a href="${pageContext.request.contextPath}/checkout" class="btn btn-primary">Tiến hành đặt hàng</a>
                        </div>
                    </div>
                </div>
            </c:otherwise>
        </c:choose>
    </div>
</section>

<jsp:include page="/WEB-INF/views/layout/footer.jsp"/>
