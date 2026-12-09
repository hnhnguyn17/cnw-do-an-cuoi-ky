# Nghiệm thu giao diện Atelier Da

Ngày 08–09/12/2026. **Đạt nghiệm thu chức năng FR-01 đến FR-08 trên cụm QA local** cho bản làm việc của Trí trên nhánh `feat/tri-jsp-ui-qa`, nền `develop` tại `34cd2d2`, gồm cả thay đổi giao diện chưa commit. Các mục chờ xác nhận trước khi triển khai được ghi bên dưới.

## Môi trường tích hợp

- Maven offline đóng gói thành công WAR với Java 17. Hai Tomcat 10.1.62 chạy cùng WAR, dùng MySQL 8.0.44 với dữ liệu mẫu riêng và Nginx 1.25.5 cấu hình `least_conn`. Cụm chạy trên Windows qua loopback. Maven báo không có unit test để chạy.
- SHA-256 của WAR là `c6adafeb31a5e40b43a183de4b5b39dacebb219082ba1990bcf2d1b2cce9c070`. Khi đo pool ngày 09/12, đã đối chiếu WAR, cây mã nguồn `src/` và `pom.xml` với bản đã build và kiểm thử ngày 08/12.
- Bộ [kiểm thử MVC](verify-mvc-backend.sh) đạt **40 PASS, 0 FAIL**. Bản chạy trên Windows dùng MySQL CLI local thay cho lệnh vào container và điều chỉnh đường dẫn tạm, mã hóa UTF-8. Playwright chạy Chrome với tài khoản và dữ liệu thử riêng.

## Nghiệm thu tích hợp

| Mã | Thao tác và điều kiện đạt | Kết quả thực tế |
|---|---|---|
| INT-01 · Cửa hàng và tài khoản | Lọc danh mục theo từ khóa, sắp xếp, mở chi tiết, thêm/sửa/xóa món, đăng ký, đăng nhập và đăng xuất | **PASS.** Browser hoàn thành các thao tác. ID sản phẩm thiếu hoặc sai trả 404. Đăng ký trùng email hiện lỗi tiếng Việt. Đăng xuất xóa cookie đăng nhập. |
| INT-01 · Đặt hàng và quản trị | Đặt COD, đối chiếu lịch sử hai tài khoản, sửa trạng thái đơn, tạo/sửa/xóa sản phẩm qua form JSP | **PASS.** Người đặt thấy đơn, khách thứ hai có lịch sử trống, thay đổi trạng thái đơn và dữ liệu sản phẩm được xác nhận trên DB. Khách chưa đăng nhập được chuyển từ checkout về login. |
| INT-02 · Cân bằng tải và quyền | Quan sát header qua Nginx, dùng cùng JWT và giỏ khi đổi node, thử CUSTOMER vào trang quản trị | **PASS.** 8 lượt GET qua Nginx ghi nhận cả hai giá trị `X-Served-By`. Hai node đều chấp nhận cùng JWT. Giỏ tạo trên node 1 đọc được ở node 2. CUSTOMER nhận 403 tại `/admin`. Cookie đăng nhập và giỏ có HttpOnly và SameSite=Lax. Trang chủ có CSP, X-Frame-Options=DENY và X-Content-Type-Options=nosniff. |
| INT-03 · Tồn kho và giao dịch | Gửi đồng thời 6 lần đặt với tồn đầu kỳ 2, đối chiếu số đơn và tồn, sau đó hủy và mở lại đơn | **PASS.** Đúng 2 lần đặt thành công, MySQL ghi 2 đơn và tồn về 0. Hủy 1 đơn đưa tồn lên 1. Mở lại đơn đưa tồn về 0. Xóa sản phẩm đã có đơn hiển thị lỗi nghiệp vụ. |
| INT-04 · Connection pool | Làm nóng trang sản phẩm, lấy mẫu hai node trong 80 lượt GET trực tiếp chia đều cho hai node với 8 luồng, so sánh trước và sau tải | **PASS trong cửa sổ đo.** 24 cặp mẫu trong tải. Cả hai node đều trở về mức ban đầu sau tải. Số liệu ở bảng dưới. |
| UI-09 · Responsive trên WAR | Mở cả 9 trang ở 320, 768 và 1440 px. Với checkout, orders, admin và nút metrics chạy thêm [kịch bản Playwright](verify-purchase-ui.cjs) | **PASS** ở cả 3 kích thước. Luồng trình duyệt không ghi nhận lỗi JavaScript dạng `pageerror`. |
| UI-10 · Ảnh và phông trang chủ | Chờ Chrome giải mã ảnh và tải phông xong trước khi đọc kết quả | **PASS.** Cả 7 ảnh trang chủ tải thành công. Inter và Playfair Display đã tải. Lần đo cố định trên trang chủ không ghi nhận request lỗi. Ở đợt chuyển trang liên tục trước đó có request tài nguyên ngoài bị hủy hoặc thất bại. |

| Node | Trước tải (active / idle) | Active cao nhất quan sát | Sau tải (active / idle / total) | Max cấu hình |
|---|---:|---:|---:|---:|
| tomcat-node-1 | 0 / 5 | 2 | 0 / 5 / 5 | 20 |
| tomcat-node-2 | 0 / 5 | 2 | 0 / 5 / 5 | 20 |

Bằng chứng local gồm `build.log`, `backend-final.txt`, `browser-results.txt`, `pool-results.json`, `assets-results.json` và ảnh checkout/orders/admin ở 375 và 1440 px. Dữ liệu đo pool lấy từ endpoint trực tiếp của từng node để xác định đúng nguồn mẫu.

## Hạng mục cần xác nhận trước khi triển khai

- **Docker Compose và staging — chưa nghiệm thu.** Máy QA chạy cụm bằng tiến trình native. Commit hạ tầng `8b959ed` của Nguyên nằm ngoài bản đã kiểm thử. Sau khi nhóm tích hợp, chạy lại bộ MVC và Playwright trên Compose với URL triển khai, kiểm tra thứ tự filter, cookie và header.
- **Metrics và CSRF — chờ chốt hợp đồng.** GET ẩn danh tới `/api/system/metrics` trả HTTP 200 trên bản này. Nhóm cần xác nhận endpoint dành cho demo công khai hay chỉ dành cho quản trị, cùng cơ chế CSRF mong đợi cho các POST. Chưa có kết quả nghiệm thu CSRF.
- **Chuyển hướng qua cổng tùy chọn — phát hiện khi chạy local.** Truy cập checkout qua Nginx ở cổng 18380 khi chưa đăng nhập dẫn tới URL login mất cổng. Luồng hoạt động trên cổng HTTP 80. Nguyên cần đối chiếu header Host và URL chuyển hướng nếu môi trường triển khai công bố cổng riêng.

## Bằng chứng bổ sung từ đợt kiểm tra giao diện với dữ liệu giả lập

- Maven offline đã đóng gói `target/leathershop.war` thành công. Máy dùng JDK 25 với cấu hình source/target 17 của dự án. Maven báo không có unit test trong lần build này.
- Playwright với Chrome đã mở chín JSP ở 320, 768 và 1440 px dưới context path `/atelier-qa`. Jasper của Tomcat 9.0.124 render bản sao của view trong thư mục tạm với ánh xạ taglib JSTL tương thích và dữ liệu giả lập ở request. Fixture không gọi BO, DAO, filter hoặc DB. Các kiểm tra form đọc method, đích và FormData trước khi gửi.
- Phép kiểm filter và cookie chạy riêng với class Jakarta từ bản build, JWT do thư viện dự án cấp bằng khóa tạm và request/response thử nghiệm trong bộ nhớ.
- Ảnh checkout, orders và admin ở 320 và 1440 px được lưu tạm khi chạy. Ảnh của admin ở 320 px đã giúp phát hiện nhãn bị sai bảng mã trong fragment JSP. Đã khai báo UTF-8 cho cả hai fragment và xác minh lại bằng ảnh cùng kiểm tra văn bản.

### Kết quả trên dữ liệu giả lập

| Mã | Dữ liệu và thao tác | Kết quả quan sát | Trạng thái |
|---|---|---|---|
| UI-01 · FR-01–03 | Mở home, lọc theo từ khóa/danh mục/giá, xóa lọc, mở chi tiết với tồn 4 và 0 | Danh mục dẫn đúng context. Bộ lọc giữ giá trị. Số lượng 5 vượt giới hạn 4. Khi hết hàng, không xuất hiện form thêm. Nhãn “Thêm vào giỏ” và tên mẫu có dấu, ký tự đặc biệt hiển thị đúng. | PASS trên fixture |
| UI-02 · FR-04 | Mở login và register với lỗi từ server | Email và thông tin liên hệ được điền lại, mật khẩu trống, login giữ redirect. | PASS trên fixture |
| UI-03 · FR-05 | Mở giỏ có 2 món cùng loại rồi mở giỏ trống | Form gửi đúng action, productId và quantity. Tổng hiển thị 2.500.000 ₫. Link checkout đi đúng context. | PASS trên fixture |
| UI-04 · FR-06 | Mở checkout có hàng, đọc các trường form, để trống điện thoại, thử hiển thị ghi chú sau lỗi | Có đủ receiverName, receiverPhone, shippingAddress và note. Trình duyệt chặn thiếu trường bắt buộc. Ghi chú có dấu và dấu ngoặc góc được giữ nguyên dưới dạng văn bản. | PASS trên fixture |
| UI-05 · FR-07 | Mở lịch sử có đơn SHIPPING, sau đặt hàng và trạng thái rỗng | Hiển thị “Đang giao”, dòng hàng, tổng VNĐ và thông báo tương ứng. | PASS trên fixture |
| UI-06 · FR-08 | Mở form sửa bằng bàn phím, đọc dữ liệu tạo/sửa/xóa và năm giá trị trạng thái. Render lại form lỗi và ID không hợp lệ | Đúng ID, action và route admin. Form lỗi giữ dữ liệu đang nhập cho đúng sản phẩm. Nhãn tiếng Việt hiển thị đúng. | PASS trên fixture |
| UI-07 · Metrics | Nhấn nút pool dưới context path. Giả lập HTTP 503 rồi thử lại thành công | UI báo lỗi và cho thử lại. Lần thành công hiển thị ID node và số liệu do endpoint fixture trả. | PASS trên fixture |
| UI-08 · Responsive | Kiểm tra cả chín trang ở ba kích thước, mở form admin và kiểm tra nhãn control | Không phát hiện trang tràn ngang. Kiểm tra trường input/select/textarea trong ba trang mua hàng và quản trị, cùng các nhãn của form sửa sản phẩm đều đạt. | PASS trên fixture |
| SEC-01 · Phân quyền | Gọi JwtAuthFilter của dự án cho khách ở checkout/orders/admin, CUSTOMER ở ba route và ADMIN ở admin | 3 chuyển hướng login đúng context, 1 phản hồi 403 cho CUSTOMER vào admin, 3 lượt cho phép đúng vai trò. | PASS ở cấp filter |
| SEC-02 · Cookie giỏ | Gọi CartCookieUtil với request HTTP và HTTPS | Cả hai có HttpOnly, SameSite=Lax và thời hạn dương. Secure chỉ bật cho HTTPS trong hai ca này. | PASS ở cấp utility |

## Chạy lại kiểm tra giao diện

Kịch bản `tests/verify-purchase-ui.cjs` mở checkout, orders và admin, thao tác bàn phím và gọi GET metrics. Các form nghiệp vụ được kiểm tra trước khi submit. Chạy từ thư mục gốc bằng Node với module Playwright có sẵn và Chrome. Nếu Playwright nằm ngoài đường dẫn Node thường dùng, đặt `NODE_PATH` tới thư mục node_modules chứa module đó.

1. Trên local/staging được cấp cho QA, chuẩn bị tài khoản khách có giỏ chứa hàng và ít nhất một đơn có chi tiết. Tài khoản quản trị cần nhìn thấy ít nhất một sản phẩm và một đơn.
2. Đặt `QA_BASE_URL` thành URL gốc của ứng dụng, gồm cả context path nếu có. Đặt `QA_CUSTOMER_STATE` và `QA_ADMIN_STATE` thành đường dẫn tới hai tệp Playwright storage state của tài khoản thử, nằm ngoài repo. Có thể chọn kênh trình duyệt khác qua `QA_BROWSER_CHANNEL`.
3. Chạy `node tests/verify-purchase-ui.cjs`. Thành công in một dòng PASS cho mỗi chiều rộng. Chuyển hướng về login, thiếu dữ liệu thử, HTTP lỗi hoặc sai form làm lệnh thoát với mã khác 0.
