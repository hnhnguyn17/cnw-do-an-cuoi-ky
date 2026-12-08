package com.leathershop.model.dao;

import com.leathershop.model.bean.Product;
import com.leathershop.pool.CustomConnectionPool;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class ProductDAO {

    private static final String BASE_SELECT =
            "SELECT p.id, p.category_id, c.name AS category_name, p.name, p.slug, p.leather_type, " +
            "p.color, p.price, p.stock, p.image_url, p.description, p.featured, p.created_at " +
            "FROM products p JOIN categories c ON p.category_id = c.id ";

    public List<Product> findFeatured(int limit) throws SQLException {
        if (limit <= 0) {
            return Collections.emptyList();
        }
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
            sql.append("AND (p.name LIKE ? ESCAPE '\\\\' OR p.leather_type LIKE ? ESCAPE '\\\\' OR p.color LIKE ? ESCAPE '\\\\') ");
            String escaped = escapeLikeWildcards(keyword.trim());
            String pattern = "%" + escaped + "%";
            params.add(pattern);
            params.add(pattern);
            params.add(pattern);
        }

        if ("price_asc".equals(sort)) {
            sql.append("ORDER BY p.price ASC, p.id DESC");
        } else if ("price_desc".equals(sort)) {
            sql.append("ORDER BY p.price DESC, p.id DESC");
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
        if (id <= 0) {
            return null;
        }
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

    /**
     * Truy vấn hàng loạt sản phẩm theo tập ID trong 1 câu SQL (tránh N+1 khi tải giỏ hàng).
     */
    public Map<Long, Product> findByIds(Collection<Long> ids) throws SQLException {
        Map<Long, Product> result = new LinkedHashMap<>();
        if (ids == null || ids.isEmpty()) {
            return result;
        }

        List<Long> validIds = new ArrayList<>();
        for (Long id : ids) {
            if (id != null && id > 0) {
                validIds.add(id);
            }
        }
        if (validIds.isEmpty()) {
            return result;
        }

        StringBuilder placeholders = new StringBuilder();
        for (int i = 0; i < validIds.size(); i++) {
            if (i > 0) {
                placeholders.append(",");
            }
            placeholders.append("?");
        }

        String sql = BASE_SELECT + "WHERE p.id IN (" + placeholders + ")";
        Connection conn = null;
        try {
            conn = CustomConnectionPool.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                for (int i = 0; i < validIds.size(); i++) {
                    ps.setLong(i + 1, validIds.get(i));
                }
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        Product p = mapRow(rs);
                        result.put(p.getId(), p);
                    }
                }
            }
        } finally {
            CustomConnectionPool.getInstance().releaseConnection(conn);
        }
        return result;
    }

    public long create(Product product) throws SQLException {
        String sql = "INSERT INTO products (category_id, name, slug, leather_type, color, price, stock, image_url, description, featured) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        Connection conn = null;
        try {
            conn = CustomConnectionPool.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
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
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) {
                        long id = keys.getLong(1);
                        product.setId(id);
                        return id;
                    }
                }
            }
        } finally {
            CustomConnectionPool.getInstance().releaseConnection(conn);
        }
        return 0;
    }

    public boolean update(Product product) throws SQLException {
        String sql = "UPDATE products SET category_id = ?, name = ?, leather_type = ?, color = ?, " +
                     "price = ?, stock = ?, image_url = ?, description = ?, featured = ? WHERE id = ?";
        Connection conn = null;
        try {
            conn = CustomConnectionPool.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setLong(1, product.getCategoryId());
                ps.setString(2, product.getName());
                ps.setString(3, product.getLeatherType());
                ps.setString(4, product.getColor());
                ps.setBigDecimal(5, product.getPrice());
                ps.setInt(6, product.getStock());
                ps.setString(7, product.getImageUrl());
                ps.setString(8, product.getDescription());
                ps.setBoolean(9, product.isFeatured());
                ps.setLong(10, product.getId());
                return ps.executeUpdate() > 0;
            }
        } finally {
            CustomConnectionPool.getInstance().releaseConnection(conn);
        }
    }

    public boolean isReferencedInOrders(long productId) throws SQLException {
        String sql = "SELECT 1 FROM order_items WHERE product_id = ? LIMIT 1";
        Connection conn = null;
        try {
            conn = CustomConnectionPool.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setLong(1, productId);
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next();
                }
            }
        } finally {
            CustomConnectionPool.getInstance().releaseConnection(conn);
        }
    }

    public boolean deleteById(long id) throws SQLException {
        String sql = "DELETE FROM products WHERE id = ?";
        Connection conn = null;
        try {
            conn = CustomConnectionPool.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setLong(1, id);
                return ps.executeUpdate() > 0;
            }
        } finally {
            CustomConnectionPool.getInstance().releaseConnection(conn);
        }
    }

    private String escapeLikeWildcards(String input) {
        return input
                .replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");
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
