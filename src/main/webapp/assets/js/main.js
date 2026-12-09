document.addEventListener("DOMContentLoaded", () => {
    const button = document.getElementById("refreshMetricsBtn");
    const output = document.getElementById("metricsOutput");
    if (!button || !output) return;

    button.addEventListener("click", async () => {
        button.disabled = true;
        output.textContent = "Đang đọc thông số…";
        try {
            const response = await fetch(button.dataset.metricsUrl, { cache: "no-store" });
            if (!response.ok) throw new Error("metrics");
            const { instanceId, connectionPool } = await response.json();
            output.textContent = `Node ${instanceId} · Đang dùng ${connectionPool.activeConnections} · Đang rảnh ${connectionPool.idleConnections} · Tối đa ${connectionPool.maxPoolSize}`;
        } catch {
            output.textContent = "Chưa đọc được thông số. Vui lòng thử lại.";
        } finally {
            button.disabled = false;
        }
    });
});
