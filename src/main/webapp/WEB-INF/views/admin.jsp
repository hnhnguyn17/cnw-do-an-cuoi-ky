<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:set var="pageTitle" value="Quản trị hệ thống — Atelier Da" scope="request"/>
<jsp:include page="/WEB-INF/views/layout/header.jsp"/>

<section class="section">
    <div class="container">
        <div class="section-header">
            <div>
                <h1 class="section-title">Bảng Điều Khiển Quản Trị</h1>
                <p class="section-sub">Quản lý sản phẩm đồ da, đơn hàng và giám sát CustomConnectionPool</p>
            </div>
            <div class="node-tag" style="background: var(--leather-dark);">
                Node: <c:out value="${instanceId}"/> |
                Pool: ${poolStats.activeConnections} active / ${poolStats.idleConnections} idle (Max ${poolStats.maxPoolSize})
            </div>
        </div>

        <c:if test="${param.updated == '1'}">
            <div class="alert alert-success">Đã cập nhật dữ liệu thành công.</div>
        </c:if>
        <c:if test="${not empty error}">
            <div class="alert alert-error"><c:out value="${error}"/></div>
        </c:if>

        <div class="panel" style="margin-bottom: 28px;">
            <h2 style="font-family:'Playfair Display', serif; margin-bottom:16px;">Thêm Sản Phẩm Đồ Da Mới</h2>
            <form action="${pageContext.request.contextPath}/admin" method="post" style="display:grid; grid-template-columns:repeat(auto-fit, minmax(210px, 1fr)); gap:14px;">
                <input type="hidden" name="action" value="createProduct">
                <div class="form-group">
                    <label>Danh mục</label>
                    <select name="categoryId" class="form-control">
                        <c:forEach var="cat" items="${categories}">
                            <option value="${cat.id}"><c:out value="${cat.name}"/></option>
                        </c:forEach>
                    </select>
                </div>
                <div class="form-group">
                    <label>Tên sản phẩm</label>
                    <input type="text" name="name" required class="form-control" placeholder="Ví dụ: Túi Đeo Chéo Da Bò">
                </div>
                <div class="form-group">
                    <label>Loại da</label>
                    <input type="text" name="leatherType" class="form-control" placeholder="Da bò Full-Grain">
                </div>
                <div class="form-group">
                    <label>Màu sắc</label>
                    <input type="text" name="color" class="form-control" placeholder="Nâu Cognac">
                </div>
                <div class="form-group">
                    <label>Giá bán (VNĐ)</label>
                    <input type="number" name="price" required min="1000" class="form-control" placeholder="1500000">
                </div>
                <div class="form-group">
                    <label>Số lượng tồn kho</label>
                    <input type="number" name="stock" required min="0" value="10" class="form-control">
                </div>
                <div class="form-group" style="grid-column: 1 / -1;">
                    <label>URL Hình ảnh</label>
                    <input type="url" name="imageUrl" class="form-control" placeholder="https://images.unsplash.com/...">
                </div>
                <div class="form-group" style="grid-column: 1 / -1;">
                    <label>Mô tả chi tiết</label>
                    <textarea name="description" rows="2" class="form-control"></textarea>
                </div>
                <div style="grid-column: 1 / -1; display:flex; justify-content:space-between; align-items:center;">
                    <label style="display:flex; align-items:center; gap:8px; font-weight:500;">
                        <input type="checkbox" name="featured" checked> Hiển thị ở mục Nổi bật
                    </label>
                    <button type="submit" class="btn btn-primary">Thêm sản phẩm</button>
                </div>
            </form>
        </div>

        <div class="panel table-wrap" style="margin-bottom: 28px;">
            <h2 style="font-family:'Playfair Display', serif; margin-bottom:16px;">Quản Lý Đơn Hàng</h2>
            <table>
                <thead>
                <tr>
                    <th>Mã ĐH</th>
                    <th>Khách hàng</th>
                    <th>Tổng tiền</th>
                    <th>Trạng thái</th>
                    <th>Cập nhật</th>
                </tr>
                </thead>
                <tbody>
                <c:forEach var="o" items="${orders}">
                    <tr>
                        <td>#${o.id}</td>
                        <td>
                            <c:out value="${o.receiverName}"/> (<c:out value="${o.receiverPhone}"/>)
                            <div style="font-size:0.8rem; color:var(--text-muted);"><c:out value="${o.customerEmail}"/></div>
                        </td>
                        <td><strong><fmt:formatNumber value="${o.totalAmount}" type="number" groupingUsed="true"/> đ</strong></td>
                        <td><span class="status-badge"><c:out value="${o.status}"/></span></td>
                        <td>
                            <form action="${pageContext.request.contextPath}/admin" method="post" style="display:flex; gap:6px;">
                                <input type="hidden" name="action" value="updateOrderStatus">
                                <input type="hidden" name="orderId" value="${o.id}">
                                <select name="status" class="form-control" style="padding:5px 8px; font-size:0.84rem;">
                                    <option value="PENDING" ${o.status == 'PENDING' ? 'selected' : ''}>PENDING</option>
                                    <option value="CONFIRMED" ${o.status == 'CONFIRMED' ? 'selected' : ''}>CONFIRMED</option>
                                    <option value="SHIPPING" ${o.status == 'SHIPPING' ? 'selected' : ''}>SHIPPING</option>
                                    <option value="DELIVERED" ${o.status == 'DELIVERED' ? 'selected' : ''}>DELIVERED</option>
                                    <option value="CANCELLED" ${o.status == 'CANCELLED' ? 'selected' : ''}>CANCELLED</option>
                                </select>
                                <button type="submit" class="btn btn-outline btn-sm">Lưu</button>
                            </form>
                        </td>
                    </tr>
                </c:forEach>
                </tbody>
            </table>
        </div>

        <div class="panel table-wrap">
            <h2 style="font-family:'Playfair Display', serif; margin-bottom:16px;">Danh Sách Sản Phẩm</h2>
            <table>
                <thead>
                <tr>
                    <th>ID</th>
                    <th>Tên sản phẩm</th>
                    <th>Danh mục</th>
                    <th>Giá</th>
                    <th>Kho</th>
                    <th>Thao tác</th>
                </tr>
                </thead>
                <tbody>
                <c:forEach var="p" items="${products}">
                    <tr>
                        <td>#${p.id}</td>
                        <td><c:out value="${p.name}"/></td>
                        <td><c:out value="${p.categoryName}"/></td>
                        <td><fmt:formatNumber value="${p.price}" type="number" groupingUsed="true"/> đ</td>
                        <td>${p.stock}</td>
                        <td>
                            <form action="${pageContext.request.contextPath}/admin" method="post">
                                <input type="hidden" name="action" value="deleteProduct">
                                <input type="hidden" name="productId" value="${p.id}">
                                <button type="submit" class="btn btn-danger">Xóa</button>
                            </form>
                        </td>
                    </tr>
                </c:forEach>
                </tbody>
            </table>
        </div>
    </div>
</section>

<jsp:include page="/WEB-INF/views/layout/footer.jsp"/>
