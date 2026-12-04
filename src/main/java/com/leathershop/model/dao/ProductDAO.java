package com.leathershop.model.dao;

import com.leathershop.model.bean.Product;
import com.leathershop.pool.CustomConnectionPool;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class ProductDAO {

    private static final String BASE_SELECT =
            "SELECT p.id, p.category_id, c.name AS category_name, p.name, p.slug, p.leather_type, " +
            "p.color, p.price, p.stock, p.image_url, p.description, p.featured, p.created_at " +
            "FROM products p JOIN categories c ON p.category_id = c.id ";

    public List<Product> findFeatured(int limit) throws SQLException {
        String sql = BASE_SELECT + "WHERE p.featured = 1 ORDER BY p.id DESC LIMIT ?";
        List<Product> list = new ArrayList<>();
        Connection conn = null;
        try {
            conn = CustomConnectionPool.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, limit);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        list.add(mapRow(rs));
                    }
                }
            }
        } finally {
            CustomConnectionPool.getInstance().releaseConnection(conn);
        }
        return list;
    }

    public List<Product> search(String categorySlug, String keyword, String sort) throws SQLException {
        StringBuilder sql = new StringBuilder(BASE_SELECT + "WHERE 1=1 ");
        List<Object> params = new ArrayList<>();

        if (categorySlug != null && !categorySlug.isBlank()) {
            sql.append("AND c.slug = ? ");
            params.add(categorySlug.trim());
        }
        if (keyword != null && !keyword.isBlank()) {
            sql.append("AND (p.name LIKE ? OR p.leather_type LIKE ? OR p.color LIKE ?) ");
            String pattern = "%" + keyword.trim() + "%";
            params.add(pattern);
            params.add(pattern);
            params.add(pattern);
        }

        if ("price_asc".equals(sort)) {
            sql.append("ORDER BY p.price ASC");
        } else if ("price_desc".equals(sort)) {
            sql.append("ORDER BY p.price DESC");
        } else {
            sql.append("ORDER BY p.featured DESC, p.id DESC");
        }

        List<Product> list = new ArrayList<>();
        Connection conn = null;
        try {
            conn = CustomConnectionPool.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql.toString())) {
                for (int i = 0; i < params.size(); i++) {
                    ps.setObject(i + 1, params.get(i));
                }
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        list.add(mapRow(rs));
                    }
                }
            }
        } finally {
            CustomConnectionPool.getInstance().releaseConnection(conn);
        }
        return list;
    }

    public Product findById(long id) throws SQLException {
        String sql = BASE_SELECT + "WHERE p.id = ?";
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

    public void create(Product product) throws SQLException {
        String sql = "INSERT INTO products (category_id, name, slug, leather_type, color, price, stock, image_url, description, featured) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        Connection conn = null;
        try {
            conn = CustomConnectionPool.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setLong(1, product.getCategoryId());
                ps.setString(2, product.getName());
                ps.setString(3, product.getSlug());
                ps.setString(4, product.getLeatherType());
                ps.setString(5, product.getColor());
                ps.setBigDecimal(6, product.getPrice());
                ps.setInt(7, product.getStock());
                ps.setString(8, product.getImageUrl());
                ps.setString(9, product.getDescription());
                ps.setBoolean(10, product.isFeatured());
                ps.executeUpdate();
            }
        } finally {
            CustomConnectionPool.getInstance().releaseConnection(conn);
        }
    }

    public void deleteById(long id) throws SQLException {
        String sql = "DELETE FROM products WHERE id = ?";
        Connection conn = null;
        try {
            conn = CustomConnectionPool.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setLong(1, id);
                ps.executeUpdate();
            }
        } finally {
            CustomConnectionPool.getInstance().releaseConnection(conn);
        }
    }

    private Product mapRow(ResultSet rs) throws SQLException {
        Product p = new Product();
        p.setId(rs.getLong("id"));
        p.setCategoryId(rs.getLong("category_id"));
        p.setCategoryName(rs.getString("category_name"));
        p.setName(rs.getString("name"));
        p.setSlug(rs.getString("slug"));
        p.setLeatherType(rs.getString("leather_type"));
        p.setColor(rs.getString("color"));
        p.setPrice(rs.getBigDecimal("price"));
        p.setStock(rs.getInt("stock"));
        p.setImageUrl(rs.getString("image_url"));
        p.setDescription(rs.getString("description"));
        p.setFeatured(rs.getBoolean("featured"));
        p.setCreatedAt(rs.getTimestamp("created_at"));
        return p;
    }
}
