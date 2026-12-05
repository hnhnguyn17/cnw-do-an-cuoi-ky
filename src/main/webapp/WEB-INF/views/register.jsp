<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="Tạo tài khoản — Atelier Da" scope="request"/>
<jsp:include page="/WEB-INF/views/layout/header.jsp"/>

<div class="container">
    <section class="panel auth-box">
        <h1 class="section-title storefront-heading">Tạo tài khoản</h1>
        <c:if test="${not empty requestScope.error}">
            <p class="alert alert-error" role="alert"><c:out value="${requestScope.error}"/></p>
        </c:if>
        <form action="${pageContext.request.contextPath}/register" method="post">
            <div class="form-group">
                <label for="fullName">Họ và tên</label>
                <input id="fullName" type="text" name="fullName" autocomplete="name" class="form-control" required
                       value="<c:out value='${empty requestScope.error ? "" : param.fullName}'/>">
            </div>
            <div class="form-group">
                <label for="email">Email</label>
                <input id="email" type="email" name="email" autocomplete="email" class="form-control" required
                       value="<c:out value='${empty requestScope.error ? "" : param.email}'/>">
            </div>
            <div class="form-group">
                <label for="password">Mật khẩu</label>
                <input id="password" type="password" name="password" autocomplete="new-password" class="form-control" required
                       minlength="6" aria-describedby="password-hint">
                <p class="field-hint" id="password-hint">Dùng ít nhất 6 ký tự.</p>
            </div>
            <div class="form-group">
                <label for="phone">Số điện thoại (tùy chọn)</label>
                <input id="phone" type="tel" name="phone" autocomplete="tel" class="form-control"
                       value="<c:out value='${empty requestScope.error ? "" : param.phone}'/>">
            </div>
            <div class="form-group">
                <label for="address">Địa chỉ giao hàng (tùy chọn)</label>
                <input id="address" type="text" name="address" autocomplete="street-address" class="form-control"
                       value="<c:out value='${empty requestScope.error ? "" : param.address}'/>">
            </div>
            <button type="submit" class="btn btn-primary auth-submit">Đăng ký</button>
        </form>
        <p class="auth-switch">Đã có tài khoản? <a class="text-link" href="${pageContext.request.contextPath}/login">Đăng nhập</a></p>
    </section>
</div>

<jsp:include page="/WEB-INF/views/layout/footer.jsp"/>
