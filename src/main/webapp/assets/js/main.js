document.addEventListener("DOMContentLoaded", () => {
    const metricsBtn = document.getElementById("refreshMetricsBtn");
    if (metricsBtn) {
        metricsBtn.addEventListener("click", async () => {
            const output = document.getElementById("metricsOutput");
            try {
                const res = await fetch("/api/system/metrics");
                const data = await res.json();
                output.textContent = `Node: ${data.instanceId} | Active: ${data.connectionPool.activeConnections} | Idle: ${data.connectionPool.idleConnections}/${data.connectionPool.maxPoolSize}`;
            } catch (err) {
                output.textContent = "Không thể kết nối /api/system/metrics";
            }
        });
    }
});
