<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
</main>
<footer class="site-footer">
    <div class="container footer-row">
        <div>
            <strong>Atelier Da</strong> — Đồ da thủ công thật 100% (Giày tây, Túi xách, Ví da, Thắt lưng).
        </div>
        <div class="node-tag">
            <span>Tomcat Node: <c:out value="${requestScope.instanceId}"/></span>
            <button id="refreshMetricsBtn" type="button" class="btn btn-light btn-sm" style="padding:2px 8px;font-size:0.75rem;">Kiểm tra Pool</button>
            <span id="metricsOutput"></span>
        </div>
    </div>
</footer>
<script src="${pageContext.request.contextPath}/assets/js/main.js"></script>
</body>
</html>
