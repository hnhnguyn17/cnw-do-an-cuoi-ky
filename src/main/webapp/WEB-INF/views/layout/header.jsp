<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<!DOCTYPE html>
<html lang="vi">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title><c:out value="${pageTitle != null ? pageTitle : 'Atelier Da - Đồ Da Thủ Công Cao Cấp'}"/></title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/style.css">
</head>
<body>
<header class="site-header">
    <div class="container nav-bar">
        <a href="${pageContext.request.contextPath}/" class="brand">
            <span>Atelier Da</span>
        </a>
        <nav class="nav-links">
            <a href="${pageContext.request.contextPath}/">Trang chủ</a>
            <a href="${pageContext.request.contextPath}/products">Tất cả sản phẩm</a>
            <a href="${pageContext.request.contextPath}/products?category=giay-da">Giày da</a>
            <a href="${pageContext.request.contextPath}/products?category=tui-xach-da">Túi xách</a>
            <a href="${pageContext.request.contextPath}/products?category=vi-da">Ví da</a>
            <a href="${pageContext.request.contextPath}/products?category=that-lung-da">Thắt lưng</a>
        </nav>
        <div class="nav-actions">
            <a href="${pageContext.request.contextPath}/cart" class="pill-badge">Giỏ hàng</a>
            <c:choose>
                <c:when test="${not empty requestScope.currentUserId}">
                    <a href="${pageContext.request.contextPath}/orders" class="pill-badge">
                        <c:out value="${requestScope.currentUserName}"/>
                    </a>
                    <c:if test="${requestScope.currentUserRole == 'ADMIN'}">
                        <a href="${pageContext.request.contextPath}/admin" class="pill-badge">Quản trị</a>
                    </c:if>
                    <a href="${pageContext.request.contextPath}/logout" class="pill-badge">Đăng xuất</a>
                </c:when>
                <c:otherwise>
                    <a href="${pageContext.request.contextPath}/login" class="pill-badge">Đăng nhập</a>
                </c:otherwise>
            </c:choose>
        </div>
    </div>
</header>
<main>
