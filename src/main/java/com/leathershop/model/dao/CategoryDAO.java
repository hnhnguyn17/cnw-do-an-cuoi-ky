package com.leathershop.model.dao;

import com.leathershop.model.bean.Category;
import com.leathershop.pool.CustomConnectionPool;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class CategoryDAO {

    public List<Category> findAll() throws SQLException {
        String sql = "SELECT id, name, slug, description FROM categories ORDER BY id ASC";
        List<Category> list = new ArrayList<>();
        Connection conn = null;
        try {
            conn = CustomConnectionPool.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Category c = new Category();
                    c.setId(rs.getLong("id"));
                    c.setName(rs.getString("name"));
                    c.setSlug(rs.getString("slug"));
                    c.setDescription(rs.getString("description"));
                    list.add(c);
                }
            }
        } finally {
            CustomConnectionPool.getInstance().releaseConnection(conn);
        }
        return list;
    }
}
