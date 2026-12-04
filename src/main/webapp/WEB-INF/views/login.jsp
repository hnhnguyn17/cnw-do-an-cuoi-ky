<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="Đăng nhập — Atelier Da" scope="request"/>
<jsp:include page="/WEB-INF/views/layout/header.jsp"/>

<div class="container">
    <div class="panel auth-box">
        <h1 class="section-title" style="font-size:1.6rem; margin-bottom:6px;">Đăng Nhập</h1>
        <p class="section-sub" style="margin-bottom:20px;">Đăng nhập bằng tài khoản Atelier Da của bạn</p>

        <c:if test="${not empty error}">
            <div class="alert alert-error"><c:out value="${error}"/></div>
        </c:if>

        <form action="${pageContext.request.contextPath}/login" method="post">
            <input type="hidden" name="redirect" value="<c:out value='${param.redirect}'/>">
            <div class="form-group">
                <label for="email">Email</label>
                <input id="email" type="email" name="email" required class="form-control" placeholder="khang@gmail.com">
            </div>
            <div class="form-group">
                <label for="password">Mật khẩu</label>
                <input id="password" type="password" name="password" required class="form-control" placeholder="••••••">
            </div>
            <button type="submit" class="btn btn-primary" style="width:100%;">Đăng nhập</button>
        </form>

        <p style="margin-top:18px; text-align:center; font-size:0.9rem; color:var(--text-muted);">
            Chưa có tài khoản?
            <a href="${pageContext.request.contextPath}/register" style="color:var(--cognac); font-weight:600;">Đăng ký ngay</a>
        </p>
        <div style="margin-top:16px; padding:12px; background:var(--surface-warm); border-radius:8px; font-size:0.82rem; color:var(--text-muted);">
            <strong>Tài khoản mẫu (mật khẩu: 123456):</strong><br>
            Khách hàng: <code>khang@gmail.com</code><br>
            Quản trị viên: <code>admin@atelierda.vn</code>
        </div>
    </div>
</div>

<jsp:include page="/WEB-INF/views/layout/footer.jsp"/>
