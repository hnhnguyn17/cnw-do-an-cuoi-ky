<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="Đăng nhập — Atelier Da" scope="request"/>
<jsp:include page="/WEB-INF/views/layout/header.jsp"/>

<div class="container">
    <section class="panel auth-box">
        <h1 class="section-title storefront-heading">Đăng nhập</h1>
        <c:if test="${not empty requestScope.error}">
            <p class="alert alert-error" role="alert"><c:out value="${requestScope.error}"/></p>
        </c:if>
        <form action="${pageContext.request.contextPath}/login" method="post">
            <input type="hidden" name="redirect" value="<c:out value='${param.redirect}'/>">
            <div class="form-group">
                <label for="email">Email</label>
                <input id="email" type="email" name="email" autocomplete="username" class="form-control" required
                       value="<c:out value='${empty requestScope.error ? "" : param.email}'/>">
            </div>
            <div class="form-group">
                <label for="password">Mật khẩu</label>
                <input id="password" type="password" name="password" autocomplete="current-password" class="form-control" required>
            </div>
            <button type="submit" class="btn btn-primary auth-submit">Đăng nhập</button>
        </form>
        <p class="auth-switch">Chưa có tài khoản? <a class="text-link" href="${pageContext.request.contextPath}/register">Đăng ký</a></p>
    </section>
</div>

<jsp:include page="/WEB-INF/views/layout/footer.jsp"/>
