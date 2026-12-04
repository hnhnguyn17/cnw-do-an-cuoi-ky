package com.leathershop.model.bo;

import com.leathershop.model.bean.Category;
import com.leathershop.model.bean.Product;
import com.leathershop.model.dao.CategoryDAO;
import com.leathershop.model.dao.ProductDAO;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;
import java.util.Locale;

public class ProductBO {

    private final ProductDAO productDAO = new ProductDAO();
    private final CategoryDAO categoryDAO = new CategoryDAO();

    public List<Category> getAllCategories() throws SQLException {
        return categoryDAO.findAll();
    }

    public List<Product> getFeaturedProducts(int limit) throws SQLException {
        return productDAO.findFeatured(limit);
    }

    public List<Product> searchProducts(String categorySlug, String keyword, String sort) throws SQLException {
        return productDAO.search(categorySlug, keyword, sort);
    }

    public Product getProductById(long id) throws SQLException {
        return productDAO.findById(id);
    }

    public void createProduct(long categoryId, String name, String leatherType, String color,
                              BigDecimal price, int stock, String imageUrl, String description, boolean featured)
            throws SQLException {
        if (name == null || name.isBlank() || price == null || price.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Tên sản phẩm và giá hợp lệ là bắt buộc.");
        }
        Product p = new Product();
        p.setCategoryId(categoryId);
        p.setName(name.trim());
        p.setSlug(toSlug(name) + "-" + System.currentTimeMillis());
        p.setLeatherType(leatherType != null && !leatherType.isBlank() ? leatherType.trim() : "Da bò thật");
        p.setColor(color != null && !color.isBlank() ? color.trim() : "Nâu");
        p.setPrice(price);
        p.setStock(Math.max(0, stock));
        p.setImageUrl(imageUrl != null && !imageUrl.isBlank()
                ? imageUrl.trim()
                : "https://images.unsplash.com/photo-1548036328-c9fa89d128fa?auto=format&fit=crop&w=800&q=80");
        p.setDescription(description != null ? description.trim() : "");
        p.setFeatured(featured);
        productDAO.create(p);
    }

    public void deleteProduct(long id) throws SQLException {
        productDAO.deleteById(id);
    }

    private String toSlug(String input) {
        return input.toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9\\s-]", "")
                .trim()
                .replaceAll("\\s+", "-");
    }
}
