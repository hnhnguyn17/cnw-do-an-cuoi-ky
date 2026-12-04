<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="Đăng ký tài khoản — Atelier Da" scope="request"/>
<jsp:include page="/WEB-INF/views/layout/header.jsp"/>

<div class="container">
    <div class="panel auth-box">
        <h1 class="section-title" style="font-size:1.6rem; margin-bottom:6px;">Tạo Tài Khoản Mới</h1>
        <p class="section-sub" style="margin-bottom:20px;">Trải nghiệm mua sắm đồ da thủ công chính hãng</p>

        <c:if test="${not empty error}">
            <div class="alert alert-error"><c:out value="${error}"/></div>
        </c:if>

        <form action="${pageContext.request.contextPath}/register" method="post">
            <div class="form-group">
                <label for="fullName">Họ và tên</label>
                <input id="fullName" type="text" name="fullName" required class="form-control">
            </div>
            <div class="form-group">
                <label for="email">Email</label>
                <input id="email" type="email" name="email" required class="form-control">
            </div>
            <div class="form-group">
                <label for="password">Mật khẩu (tối thiểu 6 ký tự)</label>
                <input id="password" type="password" name="password" minlength="6" required class="form-control">
            </div>
            <div class="form-group">
                <label for="phone">Số điện thoại</label>
                <input id="phone" type="text" name="phone" class="form-control">
            </div>
            <div class="form-group">
                <label for="address">Địa chỉ giao hàng</label>
                <input id="address" type="text" name="address" class="form-control">
            </div>
            <button type="submit" class="btn btn-primary" style="width:100%;">Đăng ký</button>
        </form>
    </div>
</div>

<jsp:include page="/WEB-INF/views/layout/footer.jsp"/>
