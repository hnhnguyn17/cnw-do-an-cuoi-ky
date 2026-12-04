# Bản Thiết Kế Hệ Thống Chi Tiết (System Design Specification)
## Dự Án: Website Kinh Doanh Đồ Da Thủ Công Trực Tuyến (Atelier Da — Leather Goods E-Commerce)

> [!IMPORTANT]
> **Tài liệu thiết kế chính thức (Single Source of Truth)** của dự án nhóm 3 người môn Công nghệ Web.
> Toàn bộ mã nguồn tuân thủ kiến trúc **MVC mở rộng (Controller - BO - DAO - Bean - View)** trên nền tảng **Java 17 + Jakarta Servlet/JSP (Apache Tomcat 10.1)**, kết hợp **MySQL 8.0**, **CustomConnectionPool**, **Bảo mật nhiều lớp**, và **Cân bằng tải Nginx**.

---

## 1. Công Nghệ & Kiến Trúc MVC (Tech Stack Specification)

Đáp ứng chuẩn chương trình học (**JSP, Servlet, Mô hình MVC**) và đầy đủ các tiêu chí nâng cao trong yêu cầu đề bài ([image.png](file:///d:/Dev/SEM%205/CNW/DoAnNhom/yeuCau/image.png)):

| Thành phần | Công nghệ sử dụng | Chi tiết & Lý do lựa chọn |
| :--- | :--- | :--- |
| **Ngôn ngữ & Web Container** | **Java 17 + Apache Tomcat 10.1** (`jakarta.servlet.*`) | Đúng chuẩn môn Công nghệ Web (Servlet/JSP MVC). Đóng gói thành 1 file `leathershop.war` chạy đồng thời trên cụm Tomcat container. |
| **Mô hình Kiến trúc** | **MVC Mở rộng (Controller - BO - DAO - Bean - View)** | - **Controller**: Các lớp `Servlet` (`@WebServlet`) tiếp nhận request, gọi BO, forward sang JSP hoặc trả JSON.<br>- **Model (BO - Business Object)**: Xử lý nghiệp vụ (tính tổng tiền, kiểm tra tồn kho, validate đơn hàng, xác thực người dùng).<br>- **Model (DAO - Data Access Object)**: Chứa câu lệnh SQL `PreparedStatement`, lấy/trả kết nối từ `CustomConnectionPool`.<br>- **Model (Bean / Entity)**: Các lớp POJO ánh xạ bảng dữ liệu (`User`, `Category`, `Product`, `Order`, `OrderItem`, `CartItem`).<br>- **View**: Các trang **JSP + JSTL + CSS/JS** render phía server. |
| **Cơ sở dữ liệu** | **MySQL 8.0** + `mysql-connector-j` | Lưu trữ danh mục đồ da (Giày da, Túi xách, Ví da, Thắt lưng), sản phẩm, người dùng, đơn hàng và chi tiết đơn hàng. |
| **Connection Pool** | **Tự viết `CustomConnectionPool.java`** | Dùng `LinkedBlockingQueue<Connection>` + `AtomicInteger` quản lý kết nối JDBC (Min: 5, Max: 20), tự động kiểm tra `isValid()` và tái sử dụng kết nối, không dùng HikariCP/DBCP. |
| **Cân bằng tải (Load Balancing)** | **Nginx** (Reverse Proxy) + **2 Tomcat Containers** (`tomcat-node-1`, `tomcat-node-2`) | Phân tải thuật toán `least_conn` + Rate Limiting (`limit_req_zone`). Xác thực **Stateless JWT lưu trong `HttpOnly Cookie`** và giỏ hàng đồng bộ DB/Cookie để chuyển node không bị mất phiên đăng nhập. |
| **An ninh & Bảo mật** | **BCrypt + JWT + Security Filters + PreparedStatement** | - Mật khẩu băm bằng **jBCrypt**.<br>- **JWT (`HttpOnly`, `SameSite=Lax`)** chống đánh cắp token qua XSS.<br>- `SecurityHeaderFilter` gắn `CSP`, `X-Frame-Options`, `X-Content-Type-Options`, `X-XSS-Protection`.<br>- `AuthFilter` & `AdminFilter` kiểm soát phân quyền.<br>- `PreparedStatement` chống SQL Injection 100%; JSTL `<c:out>` chống XSS. |

---

## 2. Sơ Đồ Kiến Trúc Tổng Thể & Luồng MVC

```mermaid
flowchart LR
    subgraph Client["Trình duyệt (Client)"]
        Browser["Người dùng / Admin<br/>(HTML/CSS/JS + Cookie JWT)"]
    end

    subgraph LB["Tầng Cân Bằng Tải & Bảo Vệ"]
        Nginx["Nginx Reverse Proxy<br/>(least_conn + Rate Limit)"]
    end

    subgraph TomcatCluster["Cụm Apache Tomcat 10.1 (Cùng chạy leathershop.war)"]
        subgraph Node1["Tomcat Node 1 (INSTANCE_ID=node-1)"]
            F1["Filters (Security + JWT + InstanceHeader)"] --> C1["Controller (Servlets)"]
            C1 --> V1["View (JSP + JSTL)"]
            C1 --> BO1["BO (Business Objects)"]
            BO1 --> DAO1["DAO (PreparedStatement)"]
            DAO1 --> Pool1["CustomConnectionPool<br/>(Min: 5, Max: 20)"]
        end
        subgraph Node2["Tomcat Node 2 (INSTANCE_ID=node-2)"]
            F2["Filters (Security + JWT + InstanceHeader)"] --> C2["Controller (Servlets)"]
            C2 --> V2["View (JSP + JSTL)"]
            C2 --> BO2["BO (Business Objects)"]
            BO2 --> DAO2["DAO (PreparedStatement)"]
            DAO2 --> Pool2["CustomConnectionPool<br/>(Min: 5, Max: 20)"]
        end
    end

    subgraph DB["Tầng Cơ Sở Dữ Liệu"]
        MySQL[("MySQL 8.0<br/>(leathershop_db)")]
    end

    Browser -- "HTTP/HTTPS + JWT HttpOnly Cookie" --> Nginx
    Nginx -- "Phân tải least_conn" --> Node1
    Nginx -- "Phân tải least_conn" --> Node2
    Pool1 -- "JDBC Connection Pool" --> MySQL
    Pool2 -- "JDBC Connection Pool" --> MySQL
```

---

## 3. Cấu Trúc Thư Mục Dự Án (Maven Webapp + Docker)

```text
DoAnNhom/
├── docker-compose.yml                  # Chạy: mysql + tomcat-node-1 + tomcat-node-2 + nginx
├── Dockerfile                          # Multi-stage build: Maven -> Apache Tomcat 10.1
├── pom.xml                             # Maven dependencies (Jakarta Servlet/JSP/JSTL, MySQL, Gson, JJWT, jBCrypt)
├── nginx/
│   └── nginx.conf                      # Cấu hình Load Balancing (least_conn) & Rate Limiting
├── database/
│   └── init.sql                        # DDL tạo bảng MySQL 8.0 + Dữ liệu mẫu đồ da (Giày, Túi, Ví, Thắt lưng)
└── src/
    └── main/
        ├── java/com/leathershop/
        │   ├── config/
        │   │   └── AppConfig.java              # Đọc biến môi trường DB_URL, JWT_SECRET, INSTANCE_ID
        │   ├── pool/
        │   │   ├── CustomConnectionPool.java   # Tự cài đặt JDBC Connection Pool
        │   │   └── PoolStats.java              # DTO thống kê active, idle, maxSize
        │   ├── filter/
        │   │   ├── EncodingFilter.java         # UTF-8 cho toàn bộ request/response
        │   │   ├── InstanceHeaderFilter.java   # Gắn header X-Served-By: node-1/node-2
        │   │   ├── SecurityHeaderFilter.java   # Gắn CSP, X-Frame-Options, X-Content-Type-Options
        │   │   └── JwtAuthFilter.java          # Giải mã JWT từ HttpOnly Cookie & kiểm tra quyền ADMIN
        │   ├── util/
        │   │   ├── JwtUtil.java                # Tạo và xác thực JWT token
        │   │   └── PasswordUtil.java           # Băm và kiểm tra mật khẩu với jBCrypt
        │   ├── model/
        │   │   ├── bean/                       # POJO / Entity
        │   │   │   ├── User.java
        │   │   │   ├── Category.java
        │   │   │   ├── Product.java
        │   │   │   ├── CartItem.java
        │   │   │   ├── Order.java
        │   │   │   └── OrderItem.java
        │   │   ├── dao/                        # Truy vấn DB qua CustomConnectionPool
        │   │   │   ├── UserDAO.java
        │   │   │   ├── CategoryDAO.java
        │   │   │   ├── ProductDAO.java
        │   │   │   └── OrderDAO.java
        │   │   └── bo/                         # Nghiệp vụ
        │   │       ├── AuthBO.java
        │   │       ├── ProductBO.java
        │   │       └── OrderBO.java
        │   └── controller/                     # Servlets (MVC Controller)
        │       ├── HomeServlet.java            # GET / (Trang chủ + sản phẩm nổi bật)
        │       ├── ProductServlet.java         # GET /products, /product-detail
        │       ├── AuthServlet.java            # /login, /register, /logout
        │       ├── CartServlet.java            # /cart (thêm, sửa, xóa sản phẩm trong giỏ)
        │       ├── CheckoutServlet.java        # /checkout (đặt hàng + trừ tồn kho)
        │       ├── OrderHistoryServlet.java    # /orders (lịch sử đơn hàng của khách)
        │       ├── AdminDashboardServlet.java  # /admin (quản lý sản phẩm, đơn hàng, thống kê)
        │       └── SystemMetricsServlet.java   # GET /api/system/metrics (Demo Load Balancing & Pool)
        └── webapp/
            ├── assets/
            │   ├── css/style.css               # Giao diện thương hiệu đồ da cao cấp (Leather Atelier)
            │   └── js/main.js                  # Tương tác giỏ hàng, filter, metrics
            └── WEB-INF/
                ├── web.xml
                └── views/
                    ├── layout/header.jsp
                    ├── layout/footer.jsp
                    ├── home.jsp
                    ├── products.jsp
                    ├── product-detail.jsp
                    ├── login.jsp
                    ├── register.jsp
                    ├── cart.jsp
                    ├── checkout.jsp
                    ├── orders.jsp
                    └── admin.jsp
```

---

## 4. Thiết Kế Cơ Sở Dữ Liệu (MySQL 8.0)

1. **`users`**: `id`, `full_name`, `email` (UNIQUE), `password_hash` (BCrypt), `phone`, `address`, `role` (`CUSTOMER` | `ADMIN`), `created_at`.
2. **`categories`**: `id`, `name` (Giày Da, Túi Xách Da, Ví Da, Thắt Lưng Da), `slug`, `description`.
3. **`products`**: `id`, `category_id` (FK), `name`, `slug`, `leather_type` (Da bò thật, Da sáp, Da Saffiano, Da cá sấu...), `color`, `price`, `stock`, `image_url`, `description`, `featured`, `created_at`.
4. **`orders`**: `id`, `user_id` (FK), `receiver_name`, `receiver_phone`, `shipping_address`, `note`, `total_amount`, `status` (`PENDING`, `CONFIRMED`, `SHIPPING`, `DELIVERED`, `CANCELLED`), `created_at`.
5. **`order_items`**: `id`, `order_id` (FK), `product_id` (FK), `product_name`, `unit_price`, `quantity`.

---

## 5. Đặc Tả Các Điểm Nhấn Chấm Điểm

### 5.1. Tự Cài Đặt `CustomConnectionPool.java`
- Dùng `LinkedBlockingQueue<Connection>` lưu các kết nối nhàn rỗi và `AtomicInteger` đếm tổng kết nối đang mở.
- Khởi tạo sẵn `MIN_POOL_SIZE = 5` kết nối, mở rộng tối đa `MAX_POOL_SIZE = 20`.
- Khi gọi `getConnection()`: lấy từ queue; nếu rỗng và `totalConnections < MAX_POOL_SIZE` thì tạo kết nối mới; nếu đã đạt trần thì `poll(5, TimeUnit.SECONDS)`. Kiểm tra `conn.isValid(2)` trước khi cấp phát.
- Khi gọi `releaseConnection(conn)`: trả lại vào queue để tái sử dụng.

### 5.2. Cân Bằng Tải & Stateless Session
- Nginx sử dụng `upstream tomcat_cluster { least_conn; server tomcat-node-1:8080; server tomcat-node-2:8080; }`.
- Người dùng đăng nhập nhận **JWT** lưu trong `HttpOnly Cookie`. Khi request nhảy giữa `node-1` và `node-2`, cả hai node đều xác thực được cùng một người dùng mà không cần Sticky Session.
- Endpoint `GET /api/system/metrics` trả về `instanceId` (`node-1` hoặc `node-2`) và thông số `CustomConnectionPool` (`activeConnections`, `idleConnections`, `maxPoolSize`) để kiểm chứng trực tiếp khi demo.
