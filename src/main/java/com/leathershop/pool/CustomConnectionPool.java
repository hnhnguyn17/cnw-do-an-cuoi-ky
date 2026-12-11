package com.leathershop.pool;

import com.leathershop.config.AppConfig;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Tự cài đặt JDBC Connection Pool sử dụng LinkedBlockingQueue và AtomicInteger.
 * Không sử dụng thư viện bên thứ ba (HikariCP/DBCP) để phục vụ bài toán tối ưu kết nối DB.
 */
public class CustomConnectionPool {

    @FunctionalInterface
    interface ConnectionFactory {
        Connection create() throws SQLException;
    }

    private static volatile CustomConnectionPool instance;

    private final int minPoolSize;
    private final int maxPoolSize;
    private final long waitTimeoutSeconds;
    private final ConnectionFactory connectionFactory;

    private final LinkedBlockingQueue<Connection> idlePool;
    private final Set<IdentityRef> leasedConnections = ConcurrentHashMap.newKeySet();
    private final AtomicInteger totalConnections = new AtomicInteger(0);
    private final AtomicInteger activeConnections = new AtomicInteger(0);
    private volatile boolean closed = false;

    private CustomConnectionPool() {
        this(
                AppConfig.getPoolMinSize(),
                AppConfig.getPoolMaxSize(),
                AppConfig.getPoolWaitTimeoutSeconds(),
                () -> DriverManager.getConnection(
                        AppConfig.getDbUrl(),
                        AppConfig.getDbUser(),
                        AppConfig.getDbPass()
                ),
                true
        );
    }

    CustomConnectionPool(int minPoolSize, int maxPoolSize, long waitTimeoutSeconds, ConnectionFactory connectionFactory) {
        this(minPoolSize, maxPoolSize, waitTimeoutSeconds, connectionFactory, false);
    }

    private CustomConnectionPool(
            int minPoolSize,
            int maxPoolSize,
            long waitTimeoutSeconds,
            ConnectionFactory connectionFactory,
            boolean loadMysqlDriver
    ) {
        if (minPoolSize < 1 || maxPoolSize < minPoolSize || waitTimeoutSeconds < 1) {
            throw new IllegalArgumentException("Tham số cấu hình Connection Pool không hợp lệ.");
        }
        if (loadMysqlDriver) {
            try {
                Class.forName("com.mysql.cj.jdbc.Driver");
            } catch (ClassNotFoundException e) {
                throw new IllegalStateException("Không tìm thấy MySQL JDBC Driver", e);
            }
        }
        this.minPoolSize = minPoolSize;
        this.maxPoolSize = maxPoolSize;
        this.waitTimeoutSeconds = waitTimeoutSeconds;
        this.connectionFactory = connectionFactory;
        this.idlePool = new LinkedBlockingQueue<>(maxPoolSize);
        initMinConnections();
    }

    public static CustomConnectionPool getInstance() {
        if (instance == null || instance.closed) {
            synchronized (CustomConnectionPool.class) {
                if (instance == null || instance.closed) {
                    instance = new CustomConnectionPool();
                }
            }
        }
        return instance;
    }

    public static void shutdownInstance() {
        synchronized (CustomConnectionPool.class) {
            if (instance != null) {
                instance.shutdown();
                instance = null;
            }
        }
    }

    private void initMinConnections() {
        for (int i = 0; i < minPoolSize; i++) {
            if (!tryReserveSlot()) {
                break;
            }
            try {
                Connection conn = connectionFactory.create();
                if (!idlePool.offer(conn)) {
                    discardDeadConnection(conn);
                    break;
                }
            } catch (SQLException e) {
                totalConnections.decrementAndGet();
                // MySQL có thể đang khởi động; kết nối sẽ được tạo lại khi có request
                break;
            }
        }
    }

    private boolean tryReserveSlot() {
        while (true) {
            int current = totalConnections.get();
            if (current >= maxPoolSize) {
                return false;
            }
            if (totalConnections.compareAndSet(current, current + 1)) {
                return true;
            }
        }
    }

    private Connection lease(Connection conn) {
        leasedConnections.add(new IdentityRef(conn));
        activeConnections.incrementAndGet();
        return conn;
    }

    /**
     * Lấy một kết nối hợp lệ từ pool. Nếu pool rỗng và chưa đạt maxPoolSize thì tạo mới;
     * nếu đã đạt trần thì chờ tối đa waitTimeoutSeconds.
     */
    public Connection getConnection() throws SQLException {
        long deadlineNanos = System.nanoTime() + TimeUnit.SECONDS.toNanos(waitTimeoutSeconds);

        while (true) {
            if (closed) {
                throw new SQLException("Connection Pool đã được đóng.");
            }

            Connection conn;
            while ((conn = idlePool.poll()) != null) {
                if (isConnectionValid(conn)) {
                    return lease(conn);
                }
                discardDeadConnection(conn);
            }

            if (tryReserveSlot()) {
                try {
                    Connection freshConn = connectionFactory.create();
                    if (closed) {
                        discardDeadConnection(freshConn);
                        throw new SQLException("Connection Pool đã được đóng.");
                    }
                    return lease(freshConn);
                } catch (SQLException e) {
                    totalConnections.decrementAndGet();
                    throw e;
                }
            }

            long remainingNanos = deadlineNanos - System.nanoTime();
            if (remainingNanos <= 0) {
                throw new SQLException("Hết thời gian chờ kết nối từ Connection Pool (đã đạt giới hạn " + maxPoolSize + ")");
            }

            try {
                conn = idlePool.poll(remainingNanos, TimeUnit.NANOSECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new SQLException("Bị gián đoạn khi chờ kết nối từ Connection Pool", e);
            }

            if (conn == null) {
                throw new SQLException("Hết thời gian chờ kết nối từ Connection Pool (đã đạt giới hạn " + maxPoolSize + ")");
            }

            if (isConnectionValid(conn)) {
                return lease(conn);
            }
            discardDeadConnection(conn);
        }
    }

    /**
     * Trả kết nối về pool để tái sử dụng. An toàn khi gọi trùng lặp hoặc khi conn == null.
     */
    public void releaseConnection(Connection conn) {
        if (conn == null) {
            return;
        }
        if (!leasedConnections.remove(new IdentityRef(conn))) {
            return;
        }
        activeConnections.updateAndGet(val -> Math.max(0, val - 1));

        if (closed) {
            discardDeadConnection(conn);
            return;
        }

        try {
            if (!conn.getAutoCommit()) {
                conn.setAutoCommit(true);
            }
        } catch (SQLException e) {
            discardDeadConnection(conn);
            return;
        }

        if (!isConnectionValid(conn) || !idlePool.offer(conn)) {
            discardDeadConnection(conn);
        }
    }

    /**
     * Đóng toàn bộ kết nối đang nhàn rỗi khi ứng dụng dừng.
     */
    public void shutdown() {
        closed = true;
        Connection conn;
        while ((conn = idlePool.poll()) != null) {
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
                minPoolSize,
                maxPoolSize,
                totalConnections.get(),
                idlePool.size(),
                activeConnections.get()
        );
    }

    /**
     * Bọc tham chiếu Connection theo danh tính (==) để tránh ảnh hưởng từ equals/hashCode của driver/proxy.
     */
    private static final class IdentityRef {
        private final Connection ref;

        private IdentityRef(Connection ref) {
            this.ref = ref;
        }

        @Override
        public boolean equals(Object o) {
            return (o instanceof IdentityRef other) && this.ref == other.ref;
        }

        @Override
        public int hashCode() {
            return System.identityHashCode(ref);
        }
    }
}
