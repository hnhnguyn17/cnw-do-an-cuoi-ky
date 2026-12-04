# Kế Hoạch Dự Án, Pipeline & Phân Công Nhiệm Vụ (3 Thành Viên)
## Dự Án: Atelier Da — Website Kinh Doanh Đồ Da Thủ Công Trực Tuyến (MVC Servlet/JSP)

---

## 1. Break Down Ý Tưởng (Idea Breakdown)

**Atelier Da** là hệ thống thương mại điện tử chuyên kinh doanh các sản phẩm đồ da thủ công (Giày da, Túi xách da, Ví da, Thắt lưng da), được xây dựng theo kiến trúc **MVC mở rộng (Controller - BO - DAO - Bean - View)** trên nền **Java 17 + Jakarta Servlet/JSP (Apache Tomcat 10.1)**.

Hệ thống được chia thành **4 phân hệ chính**:

### 1.1. Phân hệ Cửa hàng & Trải nghiệm Khách hàng (Storefront)
- **Trang chủ (`HomeServlet` -> `home.jsp`)**: Giới thiệu thương hiệu, hiển thị 4 danh mục đồ da và các sản phẩm nổi bật.
- **Tìm kiếm & Lọc sản phẩm (`ProductServlet` -> `products.jsp`)**: Lọc theo danh mục (`giay-da`, `tui-xach-da`, `vi-da`, `that-lung-da`), tìm kiếm theo từ khóa (tên, loại da, màu sắc), sắp xếp theo giá tăng/giảm.
- **Chi tiết sản phẩm (`ProductServlet` -> `product-detail.jsp`)**: Hiển thị thông số chất liệu da (Full-Grain, Crazy Horse, Veg-Tan, Saffiano...), màu sắc, số lượng tồn kho và chọn số lượng thêm vào giỏ.

### 1.2. Phân hệ Giỏ hàng & Đặt hàng (Cart & Order Transaction)
- **Giỏ hàng Stateless (`CartServlet` + `CartCookieUtil` -> `cart.jsp`)**: Thêm, cập nhật số lượng, xóa sản phẩm. Dữ liệu giỏ hàng lưu qua Cookie để **đồng bộ xuyên suốt** dù request đi qua Tomcat Node 1 hay Node 2.
- **Thanh toán & Trừ tồn kho (`CheckoutServlet` + `OrderDAO` -> `checkout.jsp`)**: Thực hiện trong **Database Transaction** (`setAutoCommit(false)` -> kiểm tra & trừ `stock` nguyên tử -> tạo `orders` & `order_items` -> `commit()` / `rollback()`).
- **Lịch sử đơn hàng (`OrderHistoryServlet` -> `orders.jsp`)**: Khách hàng theo dõi trạng thái đơn (`PENDING`, `CONFIRMED`, `SHIPPING`, `DELIVERED`, `CANCELLED`).

### 1.3. Phân hệ Xác thực, Phân quyền & Quản trị (Auth & Admin)
- **Đăng ký / Đăng nhập / Đăng xuất (`AuthServlet` -> `login.jsp`, `register.jsp`)**: Băm mật khẩu bằng **BCrypt**, cấp phát **JWT** lưu trong **`HttpOnly Cookie`**.
- **Trang Quản trị (`AdminDashboardServlet` -> `admin.jsp`)**: Chỉ `ADMIN` được truy cập; hỗ trợ thêm/xóa sản phẩm, cập nhật trạng thái đơn hàng và xem thông số Connection Pool trực tiếp.

### 1.4. Phân hệ Tải lớn, Connection Pool & Cân bằng tải (High Availability)
- **Tự cài đặt `CustomConnectionPool`**: Quản lý kết nối JDBC bằng `LinkedBlockingQueue<Connection>` + `AtomicInteger` (Min 5, Max 20), tái sử dụng kết nối, tự kiểm tra `isValid(2)`.
- **Cân bằng tải Nginx + Cụm 2 Tomcat**: Nginx điều phối `least_conn` + giới hạn tốc độ truy cập (`limit_req_zone`) tới `tomcat-node-1` và `tomcat-node-2`.
- **API Giám sát (`SystemMetricsServlet` -> `/api/system/metrics`)**: Trả về `instanceId` và thông số Pool (`activeConnections`, `idleConnections`, `maxPoolSize`) để demo trực quan.

---

## 2. Chi Tiết Yêu Cầu (Detailed Requirements)

### 2.1. Yêu cầu Chức năng (Functional Requirements)
| Mã | Chức năng | Mô tả chi tiết | Route / Thành phần |
| :--- | :--- | :--- | :--- |
| **FR-01** | Trang chủ & Danh mục | Hiển thị danh mục đồ da và tối đa 6 sản phẩm nổi bật | `GET /`, `HomeServlet` |
| **FR-02** | Tìm kiếm & Lọc | Lọc theo `category`, tìm theo `q`, sắp xếp `price_asc` / `price_desc` | `GET /products`, `ProductServlet` |
| **FR-03** | Chi tiết sản phẩm | Xem mô tả, loại da, màu sắc, tồn kho, chọn số lượng mua | `GET /product-detail?id=...` |
| **FR-04** | Đăng ký & Đăng nhập | Validate dữ liệu, kiểm tra trùng email, cấp JWT Cookie | `/register`, `/login`, `/logout` |
| **FR-05** | Quản lý Giỏ hàng | Thêm, sửa số lượng (không vượt tồn kho), xóa sản phẩm | `GET/POST /cart`, `CartServlet` |
| **FR-06** | Đặt hàng (COD) | Yêu cầu đăng nhập, trừ tồn kho bằng SQL Transaction | `GET/POST /checkout`, `OrderDAO` |
| **FR-07** | Lịch sử đơn hàng | Xem danh sách đơn và chi tiết từng món đã đặt | `GET /orders`, `OrderHistoryServlet` |
| **FR-08** | Quản trị (Admin) | Thêm/xóa sản phẩm, đổi trạng thái đơn hàng, xem Pool stats | `GET/POST /admin`, `JwtAuthFilter` |

### 2.2. Yêu cầu Phi chức năng (Non-Functional Requirements — Tiêu chí chấm điểm)
1. **Kiến trúc MVC chuẩn**: Tách bạch rõ `Controller (Servlet)` -> `BO` -> `DAO` -> `Bean` -> `View (JSP/JSTL)`. Không viết SQL trong Servlet hay JSP.
2. **Connection Pool tự viết**: Không dùng HikariCP/DBCP. Mọi DAO chỉ lấy/trả kết nối qua `CustomConnectionPool.getInstance()`.
3. **Cân bằng tải & Stateless**: Chuyển request qua lại giữa `tomcat-node-1` và `tomcat-node-2` không bị mất đăng nhập (JWT Cookie) và không mất giỏ hàng (Cart Cookie).
4. **An ninh & Bảo mật**:
   - Mật khẩu băm **jBCrypt**, không lưu plaintext.
   - `PreparedStatement` cho 100% câu SQL (chống SQL Injection).
   - JSTL `<c:out>` khi render dữ liệu người dùng (chống XSS).
   - `SecurityHeaderFilter` gắn `Content-Security-Policy`, `X-Frame-Options: DENY`, `X-Content-Type-Options: nosniff`.
   - `JwtAuthFilter` chặn truy cập trái phép vào `/checkout`, `/orders`, `/admin` (kiểm tra `role == ADMIN`).
   - Nginx Rate Limiting (`10 req/s`, `burst=25`) chống spam/DDoS cơ bản.

---

## 3. Pipeline Phát Triển & Triển Khai (Dev & Deploy Pipeline)

```mermaid
flowchart LR
    Dev["1. Code trên nhánh cá nhân<br/>(feat/nguyen-*, feat/trung-*, feat/tri-*)"] --> PR["2. Pull Request vào nhánh dev<br/>(Review chéo + Check conflict)"]
    PR --> Build["3. Maven Build<br/>(mvn clean package -> leathershop.war)"]
    Build --> Docker["4. Docker Multi-Stage Build<br/>(Tomcat 10.1 + ROOT.war)"]
    Docker --> Compose["5. Docker Compose Up<br/>(MySQL 8 + 2 Tomcat + Nginx)"]
    Compose --> Verify["6. Kiểm thử & Demo<br/>(MVC + Pool + Load Balancing + Security)"]
```

### Quy trình 5 bước từ lúc code đến khi Deploy lên mạng
1. **Giai đoạn 1 — Khởi tạo & Chuẩn hóa hợp đồng**:
   - Chốt [SYSTEM_DESIGN_PLAN.md](file:///D:/Dev/SEM%205/CNW/DoAnNhom/SYSTEM_DESIGN_PLAN.md) và [init.sql](file:///D:/Dev/SEM%205/CNW/DoAnNhom/database/init.sql) trên nhánh `main`.
2. **Giai đoạn 2 — Phát triển song song trên nhánh riêng**:
   - Mỗi thành viên tạo nhánh riêng (`feat/nguyen-infra-security`, `feat/trung-mvc-backend`, `feat/tri-jsp-ui-qa`), không sửa chéo file của nhau nếu chưa thống nhất.
3. **Giai đoạn 3 — Tích hợp & Build WAR**:
   - Merge vào `dev`, chạy `mvn clean package` kiểm tra biên dịch Java 17 và đóng gói `target/leathershop.war`.
4. **Giai đoạn 4 — Container hóa & Chạy cụm Tomcat**:
   - Chạy `docker compose up -d --build` để khởi động MySQL 8.0, `tomcat-node-1`, `tomcat-node-2` và Nginx Reverse Proxy.
   - Đưa lên mạng (VPS / Cloud hỗ trợ Docker như DigitalOcean, AWS EC2, Azure VM hoặc Render/Railway) và trỏ domain/IP công khai qua cổng 80/443.
5. **Giai đoạn 5 — Kiểm thử nghiệm thu (Verification Checklist)**:
   - Kiểm tra header `X-Served-By` luân phiên giữa `tomcat-node-1` và `tomcat-node-2` khi F5 hoặc gọi `/api/system/metrics`.
   - Kiểm tra `CustomConnectionPool`: số `idleConnections` khởi tạo = 5, tăng khi có tải và trả về pool sau khi xử lý xong.
   - Kiểm tra bảo mật: truy cập `/admin` bằng tài khoản `CUSTOMER` phải trả về `403 Forbidden`; kiểm tra Cookie `AUTH_TOKEN` có cờ `HttpOnly`.

---

## 4. Phân Công Công Việc Chi Tiết (3 Thành Viên)

| Thành viên | Vai trò chính | Phạm vi file & Module phụ trách | Đầu ra cần bàn giao (Deliverables) |
| :--- | :--- | :--- | :--- |
| **Nguyên** | **Tech Lead — Hạ tầng, Connection Pool & Bảo mật** | - `pom.xml`, `Dockerfile`, `docker-compose.yml`, `nginx/nginx.conf`<br>- `database/init.sql`<br>- `config/AppConfig.java`<br>- `pool/CustomConnectionPool.java`, `pool/PoolStats.java`<br>- `util/PasswordUtil.java`, `util/JwtUtil.java`<br>- `filter/*` (`EncodingFilter`, `InstanceHeaderFilter`, `SecurityHeaderFilter`, `JwtAuthFilter`)<br>- `controller/SystemMetricsServlet.java` | - Database chạy ổn định với dữ liệu mẫu.<br>- Connection Pool tự viết hoạt động chuẩn, không rò rỉ kết nối.<br>- Cụm 2 Tomcat + Nginx chạy qua Docker và deploy lên mạng.<br>- Hệ thống lọc bảo mật & JWT Stateless hoàn chỉnh. |
| **Trung** | **Backend MVC — Nghiệp vụ & Dữ liệu (Bean / DAO / BO / Servlet)** | - `model/bean/*` (`User`, `Category`, `Product`, `CartItem`, `Order`, `OrderItem`)<br>- `model/dao/*` (`UserDAO`, `CategoryDAO`, `ProductDAO`, `OrderDAO`)<br>- `model/bo/*` (`AuthBO`, `ProductBO`, `OrderBO`)<br>- `util/CartCookieUtil.java`<br>- `controller/*` (`HomeServlet`, `ProductServlet`, `AuthServlet`, `CartServlet`, `CheckoutServlet`, `OrderHistoryServlet`, `AdminDashboardServlet`) | - Toàn bộ luồng MVC chuẩn (Servlet -> BO -> DAO -> Pool).<br>- Transaction đặt hàng trừ tồn kho an toàn (rollback khi thiếu hàng).<br>- Tìm kiếm, lọc, sắp xếp sản phẩm & CRUD Admin chính xác.<br>- Giỏ hàng Cookie đồng bộ giữa các Tomcat node. |
| **Trí** | **Frontend JSP/JSTL, UI/UX & QA Kiểm thử** | - `src/main/webapp/WEB-INF/web.xml`<br>- `src/main/webapp/assets/css/style.css`<br>- `src/main/webapp/assets/js/main.js`<br>- `src/main/webapp/WEB-INF/views/layout/*` (`header.jsp`, `footer.jsp`)<br>- `src/main/webapp/WEB-INF/views/*.jsp` (`home`, `products`, `product-detail`, `login`, `register`, `cart`, `checkout`, `orders`, `admin`) | - Giao diện thương hiệu đồ da đồng nhất, responsive trên desktop & mobile.<br>- Toàn bộ JSP dùng JSTL `<c:out>` và `<fmt:formatNumber>` chống XSS & hiển thị tiền VNĐ chuẩn.<br>- Kịch bản test & báo cáo kết quả kiểm thử (chức năng, cân bằng tải, bảo mật) phục vụ bảo vệ đồ án. |

---

## 5. Lộ Trình Thực Hiện Đề Xuất (4 Tuần)

- **Tuần 1**: Nguyên dựng DB, `CustomConnectionPool`, `pom.xml`, Docker/Nginx khung; Trung viết Bean & DAO; Trí thiết kế `style.css` và layout `header.jsp`/`footer.jsp`.
- **Tuần 2**: Nguyên hoàn thiện Filters & JWT; Trung hoàn thiện BO & các Servlet khách hàng (`Home`, `Product`, `Auth`, `Cart`); Trí hoàn thiện các trang JSP tương ứng.
- **Tuần 3**: Trung làm `CheckoutServlet` (Transaction) & `AdminDashboardServlet`; Trí làm `checkout.jsp`, `orders.jsp`, `admin.jsp`; Nguyên ghép cụm 2 Tomcat + Nginx.
- **Tuần 4**: Trí & cả nhóm chạy test toàn diện (đặt hàng đồng thời, kiểm tra `X-Served-By` cân bằng tải, kiểm tra Pool & bảo mật), deploy lên server công khai và hoàn thiện slide thuyết trình.
