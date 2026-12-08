package com.leathershop.model.dao;

import com.leathershop.model.bean.User;
import com.leathershop.pool.CustomConnectionPool;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

public class UserDAO {

    public User findByEmail(String email) throws SQLException {
        String sql = "SELECT id, full_name, email, password_hash, phone, address, role, created_at FROM users WHERE email = ?";
        Connection conn = null;
        try {
            conn = CustomConnectionPool.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, email);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        return mapRow(rs);
                    }
                }
            }
        } finally {
            CustomConnectionPool.getInstance().releaseConnection(conn);
        }
        return null;
    }

    public User findById(long id) throws SQLException {
        String sql = "SELECT id, full_name, email, password_hash, phone, address, role, created_at FROM users WHERE id = ?";
        Connection conn = null;
        try {
            conn = CustomConnectionPool.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setLong(1, id);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        return mapRow(rs);
                    }
                }
            }
        } finally {
            CustomConnectionPool.getInstance().releaseConnection(conn);
        }
        return null;
    }

    public long create(User user) throws SQLException {
        String sql = "INSERT INTO users (full_name, email, password_hash, phone, address, role) VALUES (?, ?, ?, ?, ?, ?)";
        Connection conn = null;
        try {
            conn = CustomConnectionPool.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, user.getFullName());
                ps.setString(2, user.getEmail());
                ps.setString(3, user.getPasswordHash());
                ps.setString(4, user.getPhone());
                ps.setString(5, user.getAddress());
                ps.setString(6, user.getRole() != null ? user.getRole() : User.ROLE_CUSTOMER);
                ps.executeUpdate();
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) {
                        long id = keys.getLong(1);
                        user.setId(id);
                        return id;
                    }
                }
            }
        } finally {
            CustomConnectionPool.getInstance().releaseConnection(conn);
        }
        return 0;
    }

    private User mapRow(ResultSet rs) throws SQLException {
        User user = new User();
        user.setId(rs.getLong("id"));
        user.setFullName(rs.getString("full_name"));
        user.setEmail(rs.getString("email"));
        user.setPasswordHash(rs.getString("password_hash"));
        user.setPhone(rs.getString("phone"));
        user.setAddress(rs.getString("address"));
        user.setRole(rs.getString("role"));
        user.setCreatedAt(rs.getTimestamp("created_at"));
        return user;
    }
}
