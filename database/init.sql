CREATE DATABASE IF NOT EXISTS leathershop_db
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE leathershop_db;

SET NAMES utf8mb4;

-- 1. Bảng người dùng (Khách hàng & Quản trị viên)
CREATE TABLE IF NOT EXISTS users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    full_name VARCHAR(120) NOT NULL,
    email VARCHAR(150) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    phone VARCHAR(20),
    address VARCHAR(255),
    role ENUM('CUSTOMER', 'ADMIN') NOT NULL DEFAULT 'CUSTOMER',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 2. Bảng danh mục đồ da
CREATE TABLE IF NOT EXISTS categories (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    slug VARCHAR(100) NOT NULL UNIQUE,
    description VARCHAR(255)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 3. Bảng sản phẩm đồ da
CREATE TABLE IF NOT EXISTS products (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    category_id BIGINT NOT NULL,
    name VARCHAR(180) NOT NULL,
    slug VARCHAR(180) NOT NULL UNIQUE,
    leather_type VARCHAR(100) NOT NULL,
    color VARCHAR(60) NOT NULL,
    price DECIMAL(12, 0) NOT NULL,
    stock INT NOT NULL DEFAULT 0,
    image_url VARCHAR(500) NOT NULL,
    description TEXT,
    featured TINYINT(1) NOT NULL DEFAULT 0,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_product_category FOREIGN KEY (category_id) REFERENCES categories(id) ON DELETE RESTRICT,
    INDEX idx_product_category (category_id),
    INDEX idx_product_featured (featured),
    INDEX idx_product_price (price)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 4. Bảng đơn hàng
CREATE TABLE IF NOT EXISTS orders (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    receiver_name VARCHAR(120) NOT NULL,
    receiver_phone VARCHAR(20) NOT NULL,
    shipping_address VARCHAR(255) NOT NULL,
    note VARCHAR(255),
    total_amount DECIMAL(14, 0) NOT NULL,
    status ENUM('PENDING', 'CONFIRMED', 'SHIPPING', 'DELIVERED', 'CANCELLED') NOT NULL DEFAULT 'PENDING',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_order_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE RESTRICT,
    INDEX idx_order_user (user_id),
    INDEX idx_order_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 5. Bảng chi tiết đơn hàng
CREATE TABLE IF NOT EXISTS order_items (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    order_id BIGINT NOT NULL,
    product_id BIGINT NOT NULL,
    product_name VARCHAR(180) NOT NULL,
    unit_price DECIMAL(12, 0) NOT NULL,
    quantity INT NOT NULL,
    CONSTRAINT fk_item_order FOREIGN KEY (order_id) REFERENCES orders(id) ON DELETE CASCADE,
    CONSTRAINT fk_item_product FOREIGN KEY (product_id) REFERENCES products(id) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================
-- DỮ LIỆU MẪU (SEED DATA)
-- ============================================================

-- Mật khẩu mặc định cho tài khoản mẫu: "123456" (BCrypt hash)
INSERT IGNORE INTO users (full_name, email, password_hash, phone, address, role) VALUES
('Quản Trị Viên Atelier', 'admin@atelierda.vn', '$2a$10$vPPtv7pEqU6uo7dv5clvhuD5I6nslbK0cVtZzsLKf4VyD1BuJR9HG', '0901234567', '128 Nguyễn Huệ, Quận 1, TP.HCM', 'ADMIN'),
('Nguyễn Minh Khang', 'khang@gmail.com', '$2a$10$vPPtv7pEqU6uo7dv5clvhuD5I6nslbK0cVtZzsLKf4VyD1BuJR9HG', '0912345678', '45 Lê Lợi, Hải Châu, Đà Nẵng', 'CUSTOMER');

INSERT IGNORE INTO categories (name, slug, description) VALUES
('Giày Da', 'giay-da', 'Giày tây Oxford, Derby, Loafer và Chelsea Boot chế tác từ da bò nguyên tấm.'),
('Túi Xách Da', 'tui-xach-da', 'Túi công sở Messenger, Tote và Balo da thủ công bền bỉ theo năm tháng.'),
('Ví Da', 'vi-da', 'Ví ngang Bifold, ví đứng và Clutch cầm tay may thủ công tỉ mỉ.'),
('Thắt Lưng Da', 'that-lung-da', 'Thắt lưng da bò nguyên miếng kết hợp khóa đồng đúc nguyên khối.');

INSERT IGNORE INTO products (category_id, name, slug, leather_type, color, price, stock, image_url, description, featured) VALUES
(1, 'Giày Oxford Cap-Toe Heritage', 'giay-oxford-cap-toe-heritage', 'Da bò Full-Grain Ý', 'Nâu Patina', 2850000, 18, 'https://images.unsplash.com/photo-1614252369475-531eba835eb1?auto=format&fit=crop&w=800&q=80', 'Giày Oxford mũi cap-toe cổ điển, cấu trúc đế khâu Goodyear Welt bền bỉ, lót da cừu thoáng khí.', 1),
(1, 'Chelsea Boot Da Sáp Cổ Cao', 'chelsea-boot-da-sap', 'Da bò sáp Crazy Horse', 'Nâu Đất', 3200000, 12, 'https://images.unsplash.com/photo-1638247025967-b4e38f787b76?auto=format&fit=crop&w=800&q=80', 'Chelsea Boot phong cách bụi bặm sang trọng, càng đi lâu da càng lên màu bóng đẹp tự nhiên.', 1),
(1, 'Giày Penny Loafer Cổ Điển', 'giay-penny-loafer-co-dien', 'Da bê Box Calf', 'Đen Tuyền', 2450000, 20, 'https://images.unsplash.com/photo-1533867617858-e7b97e060509?auto=format&fit=crop&w=800&q=80', 'Thiết kế không dây tiện lợi, form ôm chân chuẩn mực, phù hợp cả công sở lẫn dạo phố.', 0),
(2, 'Túi Công Sở Messenger Classic', 'tui-cong-so-messenger-classic', 'Da bò Veg-Tan thảo mộc', 'Nâu Cognac', 3650000, 10, 'https://images.unsplash.com/photo-1548036328-c9fa89d128fa?auto=format&fit=crop&w=800&q=80', 'Đựng vừa laptop 14-15 inch, ngăn chống sốc dày dặn, khóa đồng thau không gỉ.', 1),
(2, 'Túi Tote Da Mềm Minimalist', 'tui-tote-da-mem-minimalist', 'Da hạt Mill-Dyed', 'Nâu Sô-cô-la', 2790000, 15, 'https://images.unsplash.com/photo-1590874103328-eac38a683ce7?auto=format&fit=crop&w=800&q=80', 'Phom dáng thanh lịch tối giản, không gian rộng rãi cho tài liệu và vật dụng cá nhân.', 1),
(2, 'Balo Da Du Lịch Vintage', 'balo-da-du-lich-vintage', 'Da bò Pull-Up', 'Nâu Rêu', 4100000, 8, 'https://images.unsplash.com/photo-1553062407-98eeb64c6a62?auto=format&fit=crop&w=800&q=80', 'Balo du lịch và đi làm phong cách cổ điển, dây đeo lót đệm êm ái.', 0),
(3, 'Ví Da Ngang Bifold Khâu Tay', 'vi-da-ngang-bifold-khau-tay', 'Da bò Epsom Pháp', 'Đen Carbon', 890000, 35, 'https://images.unsplash.com/photo-1627123424574-724758594e93?auto=format&fit=crop&w=800&q=80', 'Khâu tay 100% bằng chỉ sáp Nhật, 6 ngăn thẻ và 2 ngăn tiền rộng rãi, mỏng nhẹ.', 1),
(3, 'Ví Cầm Tay Clutch Doanh Nhân', 'vi-cam-tay-clutch-doanh-nhan', 'Da bò Saffiano', 'Xanh Navy', 1650000, 14, 'https://images.unsplash.com/photo-1591561954557-26941169b49e?auto=format&fit=crop&w=800&q=80', 'Ví cầm tay khóa kéo YKK Excella cao cấp, vừa điện thoại, hộ chiếu và thẻ.', 0),
(4, 'Thắt Lưng Da Bò Nguyên Miếng', 'that-lung-da-bo-nguyen-mieng', 'Da bò Full-Grain 4mm', 'Nâu Cà Phê', 750000, 40, 'https://images.unsplash.com/photo-1624222247344-550fb60583dc?auto=format&fit=crop&w=800&q=80', 'Bản rộng 3.5cm từ một lớp da nguyên khối không ép keo, mặt khóa đồng đúc nguyên chất.', 1),
(4, 'Thắt Lưng Công Sở Khóa Kim Bạc', 'that-lung-cong-so-khoa-kim-bac', 'Da bê trơn cao cấp', 'Đen Bóng', 820000, 25, 'https://images.unsplash.com/photo-1553704571-c32d20e6c74f?auto=format&fit=crop&w=800&q=80', 'Thiết kế thanh mảnh sang trọng, phối hoàn hảo cùng quần âu và giày Oxford đen.', 0);
