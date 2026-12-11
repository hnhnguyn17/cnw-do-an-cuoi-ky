package com.leathershop.pool;

import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class CustomConnectionPoolTest {

    private static final class FakeConnectionState {
        final AtomicBoolean closed = new AtomicBoolean(false);
        final AtomicBoolean valid = new AtomicBoolean(true);
        final AtomicBoolean autoCommit = new AtomicBoolean(true);
    }

    private static Connection newFakeConnection(FakeConnectionState state) {
        return (Connection) Proxy.newProxyInstance(
                Connection.class.getClassLoader(),
                new Class<?>[]{Connection.class},
                (proxy, method, args) -> {
                    switch (method.getName()) {
                        case "isClosed" -> {
                            return state.closed.get();
                        }
                        case "close" -> {
                            state.closed.set(true);
                            return null;
                        }
                        case "isValid" -> {
                            return !state.closed.get() && state.valid.get();
                        }
                        case "getAutoCommit" -> {
                            return state.autoCommit.get();
                        }
                        case "setAutoCommit" -> {
                            state.autoCommit.set((Boolean) args[0]);
                            return null;
                        }
                        case "equals" -> {
                            return proxy == args[0];
                        }
                        case "hashCode" -> {
                            return System.identityHashCode(proxy);
                        }
                        case "toString" -> {
                            return "FakeConnection@" + System.identityHashCode(proxy);
                        }
                        default -> throw new UnsupportedOperationException("Unexpected method: " + method.getName());
                    }
                }
        );
    }

    @Test
    void shouldInitializeMinConnectionsAndReuseOnRelease() throws SQLException {
        AtomicInteger created = new AtomicInteger();
        CustomConnectionPool pool = new CustomConnectionPool(3, 8, 2, () -> {
            created.incrementAndGet();
            return newFakeConnection(new FakeConnectionState());
        });

        try {
            PoolStats initial = pool.getStats();
            assertEquals(3, initial.getMinPoolSize());
            assertEquals(8, initial.getMaxPoolSize());
            assertEquals(3, initial.getTotalConnections());
            assertEquals(3, initial.getIdleConnections());
            assertEquals(0, initial.getActiveConnections());

            Connection c1 = pool.getConnection();
            assertEquals(1, pool.getStats().getActiveConnections());
            assertEquals(2, pool.getStats().getIdleConnections());

            pool.releaseConnection(c1);
            // Gọi release lần 2 phải là no-op, không âm active và không nhân đôi trong idlePool
            pool.releaseConnection(c1);

            PoolStats after = pool.getStats();
            assertEquals(3, created.get());
            assertEquals(0, after.getActiveConnections());
            assertEquals(3, after.getIdleConnections());
            assertEquals(3, after.getTotalConnections());
        } finally {
            pool.shutdown();
        }
    }

    @Test
    void shouldDrainDeadConnectionsAndResetDirtyAutoCommit() throws SQLException {
        List<FakeConnectionState> states = new ArrayList<>();
        CustomConnectionPool pool = new CustomConnectionPool(3, 5, 2, () -> {
            FakeConnectionState st = new FakeConnectionState();
            states.add(st);
            return newFakeConnection(st);
        });

        try {
            // Đánh dấu toàn bộ 3 kết nối ban đầu đã hết hạn (giống MySQL wait_timeout)
            states.forEach(s -> s.valid.set(false));

            Connection fresh = pool.getConnection();
            assertTrue(fresh.isValid(2));
            assertEquals(4, states.size());
            assertEquals(1, pool.getStats().getTotalConnections());
            assertEquals(1, pool.getStats().getActiveConnections());
            assertEquals(0, pool.getStats().getIdleConnections());

            // Giả lập DAO quên bật lại autoCommit sau transaction
            fresh.setAutoCommit(false);
            pool.releaseConnection(fresh);

            Connection reused = pool.getConnection();
            assertSame(fresh, reused);
            assertTrue(reused.getAutoCommit(), "Pool phải tự khôi phục autoCommit=true khi trả kết nối");
            pool.releaseConnection(reused);
        } finally {
            pool.shutdown();
        }
    }

    @Test
    void shouldHandleHighConcurrencyWithoutExceedingMaxOrLeaking() throws Exception {
        AtomicInteger created = new AtomicInteger();
        CustomConnectionPool pool = new CustomConnectionPool(2, 6, 3, () -> {
            created.incrementAndGet();
            return newFakeConnection(new FakeConnectionState());
        });

        ExecutorService executor = Executors.newFixedThreadPool(24);
        try {
            List<Callable<Void>> tasks = new ArrayList<>();
            for (int i = 0; i < 60; i++) {
                tasks.add(() -> {
                    Connection conn = pool.getConnection();
                    try {
                        PoolStats snapshot = pool.getStats();
                        assertTrue(snapshot.getTotalConnections() <= 6, "Không được vượt quá maxPoolSize=6");
                        Thread.sleep(15);
                    } finally {
                        pool.releaseConnection(conn);
                    }
                    return null;
                });
            }

            List<Future<Void>> futures = executor.invokeAll(tasks);
            for (Future<Void> f : futures) {
                f.get();
            }

            PoolStats finalStats = pool.getStats();
            assertTrue(created.get() <= 6);
            assertEquals(0, finalStats.getActiveConnections());
            assertEquals(finalStats.getTotalConnections(), finalStats.getIdleConnections());
        } finally {
            executor.shutdownNow();
            pool.shutdown();
        }
    }

    @Test
    void shouldTimeoutWhenPoolIsExhaustedAndRejectAfterShutdown() throws SQLException {
        CustomConnectionPool pool = new CustomConnectionPool(1, 2, 1,
                () -> newFakeConnection(new FakeConnectionState()));

        Connection c1 = pool.getConnection();
        Connection c2 = pool.getConnection();
        try {
            assertThrows(SQLException.class, pool::getConnection);
        } finally {
            pool.releaseConnection(c1);
            pool.releaseConnection(c2);
        }

        pool.shutdown();
        assertEquals(0, pool.getStats().getIdleConnections());
        assertThrows(SQLException.class, pool::getConnection);
    }
}
