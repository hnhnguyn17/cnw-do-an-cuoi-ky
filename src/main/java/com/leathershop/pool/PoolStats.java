package com.leathershop.pool;

/**
 * DTO chứa thông số trạng thái hiện tại của CustomConnectionPool.
 */
public class PoolStats {
    private final int minPoolSize;
    private final int maxPoolSize;
    private final int totalConnections;
    private final int idleConnections;
    private final int activeConnections;

    public PoolStats(int minPoolSize, int maxPoolSize, int totalConnections, int idleConnections, int activeConnections) {
        this.minPoolSize = minPoolSize;
        this.maxPoolSize = maxPoolSize;
        this.totalConnections = totalConnections;
        this.idleConnections = idleConnections;
        this.activeConnections = activeConnections;
    }

    public int getMinPoolSize() {
        return minPoolSize;
    }

    public int getMaxPoolSize() {
        return maxPoolSize;
    }

    public int getTotalConnections() {
        return totalConnections;
    }

    public int getIdleConnections() {
        return idleConnections;
    }

    public int getActiveConnections() {
        return activeConnections;
    }
}
