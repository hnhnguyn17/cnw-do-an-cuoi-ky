<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="vi">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title><c:out value="${empty requestScope.pageTitle ? 'Atelier Da' : requestScope.pageTitle}"/></title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/style.css">
</head>
<body>
<a class="skip-link" href="#noi-dung">Đến nội dung chính</a>
<header class="site-header">
    <div class="container masthead">
        <a class="brand" href="${pageContext.request.contextPath}/" aria-label="Atelier Da — Trang chủ">Atelier Da</a>
        <nav class="nav-actions" aria-label="Mua sắm và tài khoản">
            <a class="cart-link" href="${pageContext.request.contextPath}/cart">Giỏ hàng</a>
            <c:choose>
                <c:when test="${not empty requestScope.currentUserId}">
                    <details class="account">
                        <summary>Tài khoản</summary>
                        <div class="account-links">
                            <c:if test="${not empty requestScope.currentUserName}">
                                <span class="account-name"><c:out value="${requestScope.currentUserName}"/></span>
                            </c:if>
                            <a href="${pageContext.request.contextPath}/orders">Đơn hàng của tôi</a>
                            <c:if test="${requestScope.currentUserRole == 'ADMIN'}">
                                <a href="${pageContext.request.contextPath}/admin">Quản trị</a>
                            </c:if>
                            <a href="${pageContext.request.contextPath}/logout">Đăng xuất</a>
                        </div>
                    </details>
                </c:when>
                <c:otherwise>
                    <a href="${pageContext.request.contextPath}/login">Đăng nhập</a>
                </c:otherwise>
            </c:choose>
        </nav>
    </div>
    <nav class="catalog-nav" aria-label="Danh mục cửa hàng">
        <div class="container nav-links">
            <a href="${pageContext.request.contextPath}/products">Tất cả sản phẩm</a>
            <a href="${pageContext.request.contextPath}/products?category=giay-da">Giày da</a>
            <a href="${pageContext.request.contextPath}/products?category=tui-xach-da">Túi xách</a>
            <a href="${pageContext.request.contextPath}/products?category=vi-da">Ví da</a>
            <a href="${pageContext.request.contextPath}/products?category=that-lung-da">Thắt lưng</a>
        </div>
    </nav>
</header>
<main id="noi-dung" tabindex="-1">
