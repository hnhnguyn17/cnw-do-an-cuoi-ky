<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
</main>
<footer class="site-footer">
    <div class="container footer-row">
        <div>
            <a class="brand" href="${pageContext.request.contextPath}/">Atelier Da</a>
            <p>Giày, túi xách, ví và thắt lưng da thủ công.</p>
        </div>
        <div class="footer-metrics">
            <c:if test="${not empty requestScope.instanceId}">
                <span>Tomcat <c:out value="${requestScope.instanceId}"/></span>
            </c:if>
            <button id="refreshMetricsBtn" data-metrics-url="${pageContext.request.contextPath}/api/system/metrics" type="button" class="btn btn-light btn-sm">Kiểm tra pool</button>
            <output id="metricsOutput" aria-live="polite"></output>
        </div>
    </div>
</footer>
<script src="${pageContext.request.contextPath}/assets/js/main.js"></script>
</body>
</html>
