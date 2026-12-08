# Tài Liệu Kỹ Thuật Backend MVC — Dự Án Atelier Da

> **Phân hệ phụ trách:** Backend MVC — Nghiệp vụ & Dữ liệu (`Bean`, `DAO`, `BO`, `CartCookieUtil`, `Servlets`)  
> **Thành viên thực hiện:** Hoàng Trung  
> **Nền tảng:** Java 17 · Jakarta Servlet 6.0 / JSP 3.1 / JSTL 3.0 · MySQL 8.0 · Apache Tomcat 10.1 (Cluster 2 Nodes + Nginx)

---

## 1. Kiến Trúc MVC Mở Rộng (Controller – BO – DAO – Bean – View)

Toàn bộ luồng xử lý nghiệp vụ tách bạch hoàn toàn trách nhiệm giữa 5 tầng; **không có SQL trong Servlet/JSP** và **không có HTML trong Servlet**:

```mermaid
flowchart LR
    Client["Client Browser<br/>(AUTH_TOKEN + CART_ITEMS Cookies)"] --> Filters["Filter Chain<br/>(Encoding / Security / Instance / JwtAuth)"]
    Filters --> Ctrl["Controller (Servlets)<br/>Nhận HTTP, parse input, PRG redirect/forward"]
    Ctrl --> BO["Model - BO (Business Object)<br/>Validate dữ liệu, nghiệp vụ, tính tổng tiền"]
    BO --> DAO["Model - DAO (Data Access Object)<br/>PreparedStatement, Transaction, Batch SQL"]
    DAO --> Pool["CustomConnectionPool<br/>(Min 5 · Max 20 · LinkedBlockingQueue)"]
    Pool --> DB[("MySQL 8.0<br/>leathershop_db")]
    Ctrl --> View["View (JSP + JSTL)<br/>Render HTML + <c:out> chống XSS"]
```

### Danh mục các lớp thuộc phân hệ Backend MVC
- **`model/bean/`**: `User`, `Category`, `Product`, `CartItem`, `Order`, `OrderItem` (triển khai `Serializable`, hằng số `ROLE_*` / `STATUS_*`, bảo vệ null/âm, ẩn `passwordHash` khỏi `User.toString()`).
- **`model/dao/`**: `UserDAO`, `CategoryDAO`, `ProductDAO`, `OrderDAO` (100% `PreparedStatement`, luôn `releaseConnection(conn)` trong `finally`).
- **`model/bo/`**: `AuthBO`, `ProductBO`, `OrderBO`.
- **`util/`**: `CartCookieUtil`.
- **`controller/`**: `HomeServlet`, `ProductServlet`, `AuthServlet`, `CartServlet`, `CheckoutServlet`, `OrderHistoryServlet`, `AdminDashboardServlet`.

---

## 2. Bảng Định Tuyến & Hợp Đồng Servlet

| Endpoint | Method | Phân quyền | BO / Util sử dụng | Kết quả |
| :--- | :--- | :--- | :--- | :--- |
| `/`, `/home` | `GET` | Công khai | `ProductBO` | Forward `home.jsp` (danh mục + 6 SP nổi bật) |
| `/products` | `GET` | Công khai | `ProductBO` | Forward `products.jsp` (lọc `category`, `q`, `sort`) |
| `/product-detail` | `GET` | Công khai | `ProductBO` | Forward `product-detail.jsp` (`404` nếu `id` không hợp lệ/không tồn tại) |
| `/login`, `/register` | `GET` / `POST` | Công khai | `AuthBO`, `JwtUtil` | Cấp cookie `AUTH_TOKEN` (`HttpOnly`, `SameSite=Lax`), kiểm tra Open Redirect |
| `/logout` | `GET` / `POST` | Công khai | — | Xóa cookie `AUTH_TOKEN` (`MaxAge=0`), redirect `/` |
| `/cart` | `GET` / `POST` | Công khai | `CartCookieUtil`, `ProductBO` | Thêm/cập nhật/xóa giỏ có giới hạn theo tồn kho thực tế, PRG redirect `/cart` |
| `/checkout` | `GET` / `POST` | Đã đăng nhập | `CartCookieUtil`, `AuthBO`, `OrderBO` | Transaction tạo đơn + trừ tồn kho, xóa giỏ hàng, redirect `/orders?success=1` |
| `/orders` | `GET` | Đã đăng nhập | `OrderBO` | Forward `orders.jsp` (lịch sử đơn của `currentUserId`) |
| `/admin` | `GET` / `POST` | `ADMIN` (`403` nếu khác) | `ProductBO`, `OrderBO`, `CustomConnectionPool` | CRUD sản phẩm (`createProduct`, `updateProduct`, `deleteProduct`), đổi trạng thái đơn (`updateOrderStatus`) |

---

## 3. Thiết Kế Giỏ Hàng Stateless Qua Cụm Nhiều Tomcat Node

Do hệ thống cân bằng tải Nginx dùng thuật toán `least_conn` không phụ thuộc Sticky Session, giỏ hàng **không lưu trong `HttpSession`** mà lưu dưới dạng cookie `CART_ITEMS` (`productId:qty,...`, URL-encoded):

- **Đồng bộ xuyên cụm**: Request thêm hàng trên `tomcat-node-1` được đọc lại chính xác ngay lập tức khi request kế tiếp đi vào `tomcat-node-2`.
- **Tối ưu truy vấn (Batch Lookup)**: `CartCookieUtil.loadCartItems()` gom toàn bộ `productId` trong giỏ và gọi `ProductDAO.findByIds(...)` (`WHERE p.id IN (?, ?, ...)`) — chỉ tốn **1 câu SQL** thay vì N câu.
- **Bảo mật & Chống phình cookie**:
  - Cookie gắn `HttpOnly`, `SameSite=Lax`, và `Secure` khi chạy sau HTTPS (`X-Forwarded-Proto: https`).
  - Giới hạn tối đa 50 dòng sản phẩm/giỏ và số lượng tối đa 999/món; giá thanh toán luôn được tính lại từ MySQL (không tin giá từ phía client).

---

## 4. Thiết Kế SQL Transaction, Chống Deadlock & Tối Ưu Truy Vấn

### 4.1. Luồng Transaction Đặt Hàng (`OrderDAO.createOrder`)

```mermaid
sequenceDiagram
    participant C as CheckoutServlet
    participant BO as OrderBO
    participant DAO as OrderDAO
    participant DB as MySQL 8.0 (InnoDB)

    C->>BO: placeOrder(userId, info, cartItems)
    BO->>DAO: createOrder(order)
    DAO->>DB: setAutoCommit(false)
    DAO->>DB: INSERT INTO orders (status='PENDING')
    Note over DAO: Sắp xếp items theo productId ASC (tránh deadlock)
    loop Từng OrderItem
        DAO->>DB: UPDATE products SET stock = stock - ? WHERE id = ? AND stock >= ?
        alt updated == 0 (hết hàng)
            DAO->>DB: ROLLBACK
            DAO-->>C: SQLException ("Không đủ số lượng tồn kho")
        end
    end
    DAO->>DB: Batch INSERT INTO order_items
    DAO->>DB: COMMIT & setAutoCommit(true) & releaseConnection
    DAO-->>C: orderId
```

- **Chống âm kho khi truy cập đồng thời (Concurrency)**: Điều kiện nguyên tử `WHERE id = ? AND stock >= ?` đảm bảo ở mức InnoDB row lock rằng không bao giờ xảy ra overselling dù nhiều request đặt cùng lúc trên cả 2 Tomcat node.
- **Chống Deadlock**: Danh sách `order_items` luôn được sắp xếp theo `productId ASC` trước khi khóa dòng `products`.

### 4.2. Hoàn / Trừ Tồn Kho Nguyên Tử Khi Đổi Trạng Thái Đơn (`OrderDAO.updateStatus`)
- Khóa hàng đơn hàng bằng `SELECT status FROM orders WHERE id = ? FOR UPDATE` trong Transaction.
- Chuyển từ trạng thái khác sang `CANCELLED` -> tự động cộng hoàn lại `stock` cho tất cả sản phẩm trong đơn.
- Mở lại đơn từ `CANCELLED` sang trạng thái khác -> kiểm tra và trừ lại tồn kho nguyên tử (rollback nếu không đủ hàng).

### 4.3. Khử N+1 Query (`OrderDAO.queryOrders`)
- Khi hiển thị danh sách đơn hàng (`/orders` và `/admin`), toàn bộ `order_items` được nạp trong **1 câu SQL batch** `WHERE order_id IN (?, ?, ...)` thay vì truy vấn lặp cho từng đơn hàng.

---

## 5. Bảo Mật & Kiểm Soát Toàn Vẹn Dữ Liệu Tầng Backend

- **SQL Injection**: 100% dùng `PreparedStatement` tham số hóa.
- **BCrypt & Auth**: `AuthBO` validate email, độ dài mật khẩu `6–72` ký tự (tránh BCrypt cắt cụt trên 72 byte), bắt trùng email cả khi đăng ký đồng thời (`SQLIntegrityConstraintViolationException`).
- **Open Redirect**: `AuthServlet` chỉ chấp nhận `redirect` nội bộ bắt đầu bằng `/` và không chứa `//`, `/\`, `\r`, `\n`.
- **An toàn URL ảnh & Slug tiếng Việt**: `ProductBO` chỉ cho phép `imageUrl` có scheme `http://` hoặc `https://` (chặn `javascript:`), chuẩn hóa tên tiếng Việt có dấu bằng `Normalizer.Form.NFD` (`đ→d`) khi tạo slug.
- **Toàn vẹn khóa ngoại**: `ProductBO.deleteProduct` kiểm tra `isReferencedInOrders` và trả thông báo tiếng Việt thân thiện khi sản phẩm đã xuất hiện trong lịch sử đơn hàng.

---

## 6. Kiểm Thử Nghiệm Thu Tự Động (E2E Verification)

Kịch bản kiểm thử tự động [tests/verify-mvc-backend.sh](../tests/verify-mvc-backend.sh) chạy trực tiếp trên cụm Docker Compose (`mysql` + `tomcat-node-1` + `tomcat-node-2` + `nginx`):

```bash
docker compose up -d --build
bash tests/verify-mvc-backend.sh
```

| Nhóm kiểm thử | Hạng mục xác minh | Kết quả |
| :--- | :--- | :--- |
| **Cluster & Storefront** | Health 2 node + Nginx, `/`, `/products` (filter/sort), `/product-detail` (200 & 404) | PASS (6/6) |
| **Stateless Auth & RBAC** | `AUTH_TOKEN` có `HttpOnly` + `SameSite=Lax`, `/orders` 200 trên cả 2 node, khách vào `/admin` bị `403` | PASS (5/5) |
| **Stateless Cart** | `CART_ITEMS` có `HttpOnly` + `SameSite=Lax`, thêm giỏ ở `node-1` đọc được ở `node-2` | PASS (3/3) |
| **Admin CRUD & Validate** | Chặn `javascript:` URL, tạo SP tiếng Việt chuẩn hóa slug, `updateProduct` lưu DB | PASS (7/7) |
| **Concurrency Transaction** | `stock=2`, bắn 6 request đặt hàng song song vào cả 2 node -> đúng 2 đơn thành công, `stock=0` | PASS (3/3) |
| **FK Delete & Cancel Stock** | Chặn xóa SP đã có đơn (thông báo thân thiện), hủy đơn hoàn `stock=1`, xóa SP chưa có đơn thành công | PASS (4/4) |
| **Connection Pool Leak** | `/api/system/metrics` trả `activeConnections: 0` trên cả `node-1` và `node-2` | PASS (2/2) |
| **Tổng cộng** | **30 / 30 test cases** | **PASS 100%** |
