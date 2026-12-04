package com.leathershop.pool;

import com.leathershop.config.AppConfig;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Tự cài đặt JDBC Connection Pool sử dụng LinkedBlockingQueue và AtomicInteger.
 * Không sử dụng thư viện bên thứ ba (HikariCP/DBCP) để phục vụ bài toán tối ưu kết nối DB.
 */
public class CustomConnectionPool {

    private static final int MIN_POOL_SIZE = 5;
    private static final int MAX_POOL_SIZE = 20;
    private static final long WAIT_TIMEOUT_SECONDS = 5;

    private static volatile CustomConnectionPool instance;

    private final LinkedBlockingQueue<Connection> idlePool = new LinkedBlockingQueue<>(MAX_POOL_SIZE);
    private final AtomicInteger totalConnections = new AtomicInteger(0);
    private final AtomicInteger activeConnections = new AtomicInteger(0);

    private CustomConnectionPool() {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            throw new IllegalStateException("Không tìm thấy MySQL JDBC Driver", e);
        }
        initMinConnections();
    }

    public static CustomConnectionPool getInstance() {
        if (instance == null) {
            synchronized (CustomConnectionPool.class) {
                if (instance == null) {
                    instance = new CustomConnectionPool();
                }
            }
        }
        return instance;
    }

    private void initMinConnections() {
        for (int i = 0; i < MIN_POOL_SIZE; i++) {
            try {
                Connection conn = createNewConnection();
                idlePool.offer(conn);
            } catch (SQLException e) {
                // MySQL có thể đang khởi động; kết nối sẽ được tạo lại khi có request
                break;
            }
        }
    }

    private Connection createNewConnection() throws SQLException {
        Connection conn = DriverManager.getConnection(
                AppConfig.getDbUrl(),
                AppConfig.getDbUser(),
                AppConfig.getDbPass()
        );
        totalConnections.incrementAndGet();
        return conn;
    }

    /**
     * Lấy một kết nối hợp lệ từ pool. Nếu pool rỗng và chưa đạt MAX_POOL_SIZE thì tạo mới;
     * nếu đã đạt trần thì chờ tối đa WAIT_TIMEOUT_SECONDS.
     */
    public Connection getConnection() throws SQLException {
        Connection conn = idlePool.poll();

        if (conn != null) {
            if (isConnectionValid(conn)) {
                activeConnections.incrementAndGet();
                return conn;
            }
            discardDeadConnection(conn);
        }

        if (totalConnections.get() < MAX_POOL_SIZE) {
            synchronized (this) {
                if (totalConnections.get() < MAX_POOL_SIZE) {
                    Connection freshConn = createNewConnection();
                    activeConnections.incrementAndGet();
                    return freshConn;
                }
            }
        }

        try {
            conn = idlePool.poll(WAIT_TIMEOUT_SECONDS, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new SQLException("Bị gián đoạn khi chờ kết nối từ Connection Pool", e);
        }

        if (conn == null) {
            throw new SQLException("Hết thời gian chờ kết nối từ Connection Pool (đã đạt giới hạn " + MAX_POOL_SIZE + ")");
        }

        if (!isConnectionValid(conn)) {
            discardDeadConnection(conn);
            Connection freshConn = createNewConnection();
            activeConnections.incrementAndGet();
            return freshConn;
        }

        activeConnections.incrementAndGet();
        return conn;
    }

    /**
     * Trả kết nối về pool để tái sử dụng.
     */
    public void releaseConnection(Connection conn) {
        if (conn == null) {
            return;
        }
        activeConnections.updateAndGet(val -> Math.max(0, val - 1));

        if (!isConnectionValid(conn) || !idlePool.offer(conn)) {
            discardDeadConnection(conn);
        }
    }

    private boolean isConnectionValid(Connection conn) {
        try {
            return conn != null && !conn.isClosed() && conn.isValid(2);
        } catch (SQLException e) {
            return false;
        }
    }

    private void discardDeadConnection(Connection conn) {
        totalConnections.updateAndGet(val -> Math.max(0, val - 1));
        try {
            if (conn != null && !conn.isClosed()) {
                conn.close();
            }
        } catch (SQLException ignored) {
        }
    }

    public PoolStats getStats() {
        return new PoolStats(
                MIN_POOL_SIZE,
                MAX_POOL_SIZE,
                totalConnections.get(),
                idlePool.size(),
                activeConnections.get()
        );
    }
}
