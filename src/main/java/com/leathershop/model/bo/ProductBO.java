package com.leathershop.model.bo;

import com.leathershop.model.bean.Category;
import com.leathershop.model.bean.Product;
import com.leathershop.model.dao.CategoryDAO;
import com.leathershop.model.dao.ProductDAO;

import java.math.BigDecimal;
import java.net.URI;
import java.net.URISyntaxException;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.text.Normalizer;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class ProductBO {

    private static final String DEFAULT_IMAGE_URL =
            "https://images.unsplash.com/photo-1548036328-c9fa89d128fa?auto=format&fit=crop&w=800&q=80";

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

    public Map<Long, Product> getProductsByIds(Collection<Long> ids) throws SQLException {
        return productDAO.findByIds(ids);
    }

    public void createProduct(long categoryId, String name, String leatherType, String color,
                              BigDecimal price, int stock, String imageUrl, String description, boolean featured)
            throws SQLException {
        Product p = buildValidatedProduct(categoryId, name, leatherType, color, price, stock, imageUrl, description, featured);
        String slugBase = toSlug(p.getName());
        p.setSlug((slugBase.isEmpty() ? "san-pham" : slugBase) + "-" + System.currentTimeMillis());
        productDAO.create(p);
    }

    public void updateProduct(long productId, long categoryId, String name, String leatherType, String color,
                              BigDecimal price, int stock, String imageUrl, String description, boolean featured)
            throws SQLException {
        if (productId <= 0) {
            throw new IllegalArgumentException("Mã sản phẩm không hợp lệ.");
        }
        Product p = buildValidatedProduct(categoryId, name, leatherType, color, price, stock, imageUrl, description, featured);
        p.setId(productId);
        boolean updated = productDAO.update(p);
        if (!updated) {
            throw new IllegalArgumentException("Không tìm thấy sản phẩm #" + productId + " để cập nhật.");
        }
    }

    public void deleteProduct(long id) throws SQLException {
        if (id <= 0) {
            throw new IllegalArgumentException("Mã sản phẩm không hợp lệ.");
        }
        if (productDAO.isReferencedInOrders(id)) {
            throw new IllegalArgumentException(
                    "Không thể xóa sản phẩm #" + id + " vì đã tồn tại trong lịch sử đơn hàng."
            );
        }
        try {
            boolean deleted = productDAO.deleteById(id);
            if (!deleted) {
                throw new IllegalArgumentException("Sản phẩm #" + id + " không tồn tại hoặc đã bị xóa.");
            }
        } catch (SQLIntegrityConstraintViolationException e) {
            throw new IllegalArgumentException(
                    "Không thể xóa sản phẩm #" + id + " vì đang được tham chiếu trong đơn hàng."
            );
        }
    }

    private Product buildValidatedProduct(long categoryId, String name, String leatherType, String color,
                                          BigDecimal price, int stock, String imageUrl, String description, boolean featured)
            throws SQLException {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Tên sản phẩm không được để trống.");
        }
        String trimmedName = name.trim();
        if (trimmedName.length() > 180) {
            throw new IllegalArgumentException("Tên sản phẩm không được vượt quá 180 ký tự.");
        }
        if (price == null || price.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Giá bán phải lớn hơn 0.");
        }
        if (stock < 0) {
            throw new IllegalArgumentException("Số lượng tồn kho không được âm.");
        }
        if (categoryDAO.findById(categoryId) == null) {
            throw new IllegalArgumentException("Danh mục sản phẩm không tồn tại.");
        }

        String sanitizedImageUrl = validateImageUrl(imageUrl);

        Product p = new Product();
        p.setCategoryId(categoryId);
        p.setName(trimmedName);
        p.setLeatherType(leatherType != null && !leatherType.isBlank() ? leatherType.trim() : "Da bò thật");
        p.setColor(color != null && !color.isBlank() ? color.trim() : "Nâu");
        p.setPrice(price);
        p.setStock(stock);
        p.setImageUrl(sanitizedImageUrl);
        p.setDescription(description != null ? description.trim() : "");
        p.setFeatured(featured);
        return p;
    }

    private String validateImageUrl(String imageUrl) {
        if (imageUrl == null || imageUrl.isBlank()) {
            return DEFAULT_IMAGE_URL;
        }
        String trimmed = imageUrl.trim();
        if (trimmed.length() > 500) {
            throw new IllegalArgumentException("URL hình ảnh không được vượt quá 500 ký tự.");
        }
        try {
            URI uri = new URI(trimmed);
            String scheme = uri.getScheme();
            if (scheme == null || (!"https".equalsIgnoreCase(scheme) && !"http".equalsIgnoreCase(scheme))) {
                throw new IllegalArgumentException("URL hình ảnh phải bắt đầu bằng http:// hoặc https://.");
            }
            if (uri.getHost() == null || uri.getHost().isBlank()) {
                throw new IllegalArgumentException("URL hình ảnh không hợp lệ.");
            }
        } catch (URISyntaxException e) {
            throw new IllegalArgumentException("URL hình ảnh không đúng định dạng.");
        }
        return trimmed;
    }

    /**
     * Chuyển tên sản phẩm tiếng Việt có dấu sang URL slug chuẩn ASCII.
     */
    String toSlug(String input) {
        if (input == null || input.isBlank()) {
            return "";
        }
        String replaced = input.replace('đ', 'd').replace('Đ', 'D');
        String normalized = Normalizer.normalize(replaced, Normalizer.Form.NFD)
                .replaceAll("\\p{InCombiningDiacriticalMarks}+", "");
        return normalized.toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9\\s-]", "")
                .trim()
                .replaceAll("[\\s-]+", "-");
    }
}
