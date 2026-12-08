#!/usr/bin/env bash
set -euo pipefail

BASE_URL="${BASE_URL:-http://localhost}"
NODE1_URL="${NODE1_URL:-http://localhost:8081}"
NODE2_URL="${NODE2_URL:-http://localhost:8082}"
MYSQL_CONTAINER="${MYSQL_CONTAINER:-leathershop-mysql}"
DB_PASS="${DB_PASS:-rootpassword}"

TMP_DIR="$(mktemp -d)"
trap 'rm -rf "$TMP_DIR"' EXIT

PASS_COUNT=0
FAIL_COUNT=0

pass() {
  echo "[PASS] $1"
  PASS_COUNT=$((PASS_COUNT + 1))
}

fail() {
  echo "[FAIL] $1"
  FAIL_COUNT=$((FAIL_COUNT + 1))
}

assert_eq() {
  local actual="$1"
  local expected="$2"
  local label="$3"
  if [[ "$actual" == "$expected" ]]; then
    pass "$label ($actual)"
  else
    fail "$label (expected=$expected, actual=$actual)"
  fi
}

mysql_query() {
  docker exec "$MYSQL_CONTAINER" mysql --default-character-set=utf8mb4 -N -s -uroot -p"$DB_PASS" leathershop_db -e "$1" 2>/dev/null
}

echo "=== 1. Wait for Nginx & Tomcat cluster ==="
for i in $(seq 1 40); do
  if curl -fsS "$NODE1_URL/api/system/metrics" >/dev/null 2>&1 && \
     curl -fsS "$NODE2_URL/api/system/metrics" >/dev/null 2>&1 && \
     curl -fsS "$BASE_URL/api/system/metrics" >/dev/null 2>&1; then
    pass "Cluster healthy (nginx + node-1 + node-2)"
    break
  fi
  if [[ "$i" -eq 40 ]]; then
    fail "Cluster did not become healthy in time"
    exit 1
  fi
  sleep 2
done

echo "=== 2. Storefront MVC (HomeServlet, ProductServlet) ==="
assert_eq "$(curl -s -o /dev/null -w '%{http_code}' "$BASE_URL/")" "200" "GET / returns 200"
assert_eq "$(curl -s -o /dev/null -w '%{http_code}' "$BASE_URL/products?category=giay-da&sort=price_asc")" "200" "GET /products filter & sort returns 200"
assert_eq "$(curl -s -o /dev/null -w '%{http_code}' "$BASE_URL/product-detail?id=1")" "200" "GET /product-detail?id=1 returns 200"
assert_eq "$(curl -s -o /dev/null -w '%{http_code}' "$BASE_URL/product-detail?id=999999")" "404" "GET /product-detail missing id returns 404"
assert_eq "$(curl -s -o /dev/null -w '%{http_code}' "$BASE_URL/product-detail?id=invalid")" "404" "GET /product-detail invalid id returns 404"

# SQL LIKE wildcard escaping (% and _ must match literally, not all products)
LIKE_PCT_RESP="$(curl -s "$BASE_URL/products?q=%25")"
if echo "$LIKE_PCT_RESP" | grep -q "Chưa tìm thấy sản phẩm"; then
  pass "GET /products?q=% escapes LIKE wildcard properly"
else
  fail "GET /products?q=% leaked wildcard matches"
fi

LIKE_UNDERSCORE_RESP="$(curl -s "$BASE_URL/products?q=_")"
if echo "$LIKE_UNDERSCORE_RESP" | grep -q "Chưa tìm thấy sản phẩm"; then
  pass "GET /products?q=_ escapes LIKE wildcard properly"
else
  fail "GET /products?q=_ leaked wildcard matches"
fi

echo "=== 3. Auth, Cookie Security & Stateless Session Across Nodes ==="
CUST_COOKIES="$TMP_DIR/cust.cookies"
CUST_HEADERS="$TMP_DIR/cust.headers"
LOGIN_CODE="$(curl -s -D "$CUST_HEADERS" -c "$CUST_COOKIES" -o /dev/null -w '%{http_code}' \
  -X POST "$BASE_URL/login" \
  --data-urlencode "email=khang@gmail.com" \
  --data-urlencode "password=123456")"
assert_eq "$LOGIN_CODE" "302" "Customer login redirects (302)"

if grep -qi 'Set-Cookie:.*AUTH_TOKEN=.*HttpOnly' "$CUST_HEADERS" && \
   grep -qi 'Set-Cookie:.*AUTH_TOKEN=.*SameSite=Lax' "$CUST_HEADERS"; then
  pass "AUTH_TOKEN cookie sets HttpOnly and SameSite=Lax"
else
  fail "AUTH_TOKEN cookie missing HttpOnly or SameSite=Lax"
fi

assert_eq "$(curl -s -b "$CUST_COOKIES" -o /dev/null -w '%{http_code}' "$NODE1_URL/orders")" "200" "Stateless JWT accepted on tomcat-node-1 (/orders)"
assert_eq "$(curl -s -b "$CUST_COOKIES" -o /dev/null -w '%{http_code}' "$NODE2_URL/orders")" "200" "Stateless JWT accepted on tomcat-node-2 (/orders)"
assert_eq "$(curl -s -b "$CUST_COOKIES" -o /dev/null -w '%{http_code}' "$BASE_URL/admin")" "403" "Customer blocked from /admin (403)"

# Register, duplicate email rejection, and POST /logout
TEST_EMAIL="e2e.trung.$(date +%s)@atelierda.vn"
REG_COOKIES="$TMP_DIR/reg.cookies"
REG_CODE="$(curl -s -c "$REG_COOKIES" -o /dev/null -w '%{http_code}' \
  -X POST "$BASE_URL/register" \
  --data-urlencode "fullName=Khách Kiểm Thử" \
  --data-urlencode "email=$TEST_EMAIL" \
  --data-urlencode "password=password123" \
  --data-urlencode "phone=0909123456" \
  --data-urlencode "address=Đà Nẵng")"
assert_eq "$REG_CODE" "302" "New user registration redirects (302)"

DUP_REG_RESP="$(curl -s -X POST "$BASE_URL/register" \
  --data-urlencode "fullName=Khách Trùng" \
  --data-urlencode "email=$TEST_EMAIL" \
  --data-urlencode "password=password123")"
if echo "$DUP_REG_RESP" | grep -q "đã được đăng ký"; then
  pass "Duplicate email registration rejected with Vietnamese error"
else
  fail "Duplicate email registration not rejected cleanly"
fi

LOGOUT_HDR="$TMP_DIR/logout.hdr"
LOGOUT_CODE="$(curl -s -D "$LOGOUT_HDR" -b "$REG_COOKIES" -o /dev/null -w '%{http_code}' \
  -X POST "$BASE_URL/logout")"
assert_eq "$LOGOUT_CODE" "302" "POST /logout redirects (302)"
if grep -qi 'Set-Cookie:.*AUTH_TOKEN=.*Max-Age=0' "$LOGOUT_HDR"; then
  pass "POST /logout clears AUTH_TOKEN cookie (Max-Age=0)"
else
  fail "POST /logout did not clear AUTH_TOKEN cookie"
fi
mysql_query "DELETE FROM users WHERE email = '$TEST_EMAIL';"

echo "=== 4. Stateless Cart Cookie Across Nodes ==="
CART_HEADERS="$TMP_DIR/cart.headers"
CART_CODE="$(curl -s -D "$CART_HEADERS" -b "$CUST_COOKIES" -c "$CUST_COOKIES" -o /dev/null -w '%{http_code}' \
  -X POST "$NODE1_URL/cart" \
  -d "action=add&productId=1&quantity=2")"
assert_eq "$CART_CODE" "302" "POST /cart add redirects (302)"

if grep -qi 'Set-Cookie:.*CART_ITEMS=.*HttpOnly' "$CART_HEADERS" && \
   grep -qi 'Set-Cookie:.*CART_ITEMS=.*SameSite=Lax' "$CART_HEADERS"; then
  pass "CART_ITEMS cookie sets HttpOnly and SameSite=Lax"
else
  fail "CART_ITEMS cookie missing HttpOnly or SameSite=Lax"
fi

NODE2_CART="$(curl -s -b "$CUST_COOKIES" "$NODE2_URL/cart")"
if echo "$NODE2_CART" | grep -q "Oxford"; then
  pass "Cart added on node-1 is readable on node-2"
else
  fail "Cart added on node-1 NOT visible on node-2"
fi

curl -s -b "$CUST_COOKIES" -c "$CUST_COOKIES" -o /dev/null -X POST "$BASE_URL/cart" -d "action=clear"

# Auto-prune stale/over-stock cart cookie entries on GET /cart
PRUNE_HDR="$TMP_DIR/prune.hdr"
curl -s -D "$PRUNE_HDR" -o /dev/null --cookie "CART_ITEMS=999999%3A5%2C1%3A999" "$BASE_URL/cart"
if grep -qi 'Set-Cookie:.*CART_ITEMS=1%3A' "$PRUNE_HDR" && ! grep -qi 'Set-Cookie:.*999999' "$PRUNE_HDR"; then
  pass "GET /cart auto-prunes deleted IDs and clamps over-stock quantities in cookie"
else
  fail "GET /cart did not auto-prune stale CART_ITEMS cookie"
fi

echo "=== 5. Admin CRUD, Vietnamese Slug & Input Validation ==="
ADMIN_COOKIES="$TMP_DIR/admin.cookies"
ADMIN_LOGIN="$(curl -s -c "$ADMIN_COOKIES" -o /dev/null -w '%{http_code}' \
  -X POST "$BASE_URL/login" \
  --data-urlencode "email=admin@atelierda.vn" \
  --data-urlencode "password=123456")"
assert_eq "$ADMIN_LOGIN" "302" "Admin login redirects (302)"
assert_eq "$(curl -s -b "$ADMIN_COOKIES" -o /dev/null -w '%{http_code}' "$BASE_URL/admin")" "200" "Admin accesses /admin (200)"

# Reject invalid image URL scheme
BAD_IMG_RESP="$(curl -s -b "$ADMIN_COOKIES" -X POST "$BASE_URL/admin" \
  --data-urlencode "action=createProduct" \
  --data-urlencode "categoryId=3" \
  --data-urlencode "name=Bad URL Test" \
  --data-urlencode "price=500000" \
  --data-urlencode "stock=1" \
  --data-urlencode "imageUrl=javascript:alert(1)")"
if echo "$BAD_IMG_RESP" | grep -q "http://"; then
  pass "ProductBO rejects non-http(s) imageUrl"
else
  fail "ProductBO did not reject javascript: imageUrl"
fi

# Create Vietnamese product for concurrency test
TEST_PROD_NAME="Ví Da Bò Thủ Công Kiểm Thử"
CREATE_CODE="$(curl -s -b "$ADMIN_COOKIES" -o /dev/null -w '%{http_code}' \
  -X POST "$BASE_URL/admin" \
  --data-urlencode "action=createProduct" \
  --data-urlencode "categoryId=3" \
  --data-urlencode "name=$TEST_PROD_NAME" \
  --data-urlencode "leatherType=Da bò Veg-Tan" \
  --data-urlencode "color=Nâu" \
  --data-urlencode "price=950000" \
  --data-urlencode "stock=2" \
  --data-urlencode "description=Sản phẩm kiểm thử tự động")"
assert_eq "$CREATE_CODE" "302" "Admin createProduct redirects (302)"

TEST_PROD_ID="$(mysql_query "SELECT id FROM products WHERE name = '$TEST_PROD_NAME' ORDER BY id DESC LIMIT 1;")"
TEST_PROD_SLUG="$(mysql_query "SELECT slug FROM products WHERE id = $TEST_PROD_ID;")"
if [[ -n "$TEST_PROD_ID" && "$TEST_PROD_SLUG" == vi-da-bo-thu-cong-kiem-thu-* ]]; then
  pass "Vietnamese slug normalized properly ($TEST_PROD_SLUG)"
else
  fail "Unexpected slug: $TEST_PROD_SLUG (id=$TEST_PROD_ID)"
fi

# Update product
UPDATE_CODE="$(curl -s -b "$ADMIN_COOKIES" -o /dev/null -w '%{http_code}' \
  -X POST "$BASE_URL/admin" \
  --data-urlencode "action=updateProduct" \
  --data-urlencode "productId=$TEST_PROD_ID" \
  --data-urlencode "categoryId=3" \
  --data-urlencode "name=$TEST_PROD_NAME" \
  --data-urlencode "leatherType=Da bò Full-Grain" \
  --data-urlencode "color=Đen" \
  --data-urlencode "price=990000" \
  --data-urlencode "stock=2" \
  --data-urlencode "description=Đã cập nhật")"
assert_eq "$UPDATE_CODE" "302" "Admin updateProduct redirects (302)"
UPDATED_PRICE="$(mysql_query "SELECT price FROM products WHERE id = $TEST_PROD_ID;")"
assert_eq "$UPDATED_PRICE" "990000" "Updated product price persisted in DB"

echo "=== 6. Concurrent Checkout Transaction (stock=2, 6 parallel orders) ==="
curl -s -b "$CUST_COOKIES" -c "$CUST_COOKIES" -o /dev/null \
  -X POST "$BASE_URL/cart" \
  -d "action=add&productId=$TEST_PROD_ID&quantity=1"

# Checkout validation error preserves submitted receiverName
BAD_CHECKOUT_RESP="$(curl -s -b "$CUST_COOKIES" \
  -X POST "$BASE_URL/checkout" \
  --data-urlencode "receiverName=Người Nhận Giữ Lại" \
  --data-urlencode "receiverPhone=123" \
  --data-urlencode "shippingAddress=45 Lê Lợi, Đà Nẵng")"
if echo "$BAD_CHECKOUT_RESP" | grep -q "Người Nhận Giữ Lại" && echo "$BAD_CHECKOUT_RESP" | grep -q "Số điện thoại"; then
  pass "Checkout validation error preserves submitted receiverName and shows error"
else
  fail "Checkout validation error did not preserve submitted receiverName"
fi

PIDS=()
for i in $(seq 1 6); do
  TARGET_URL="$NODE1_URL"
  if (( i % 2 == 0 )); then
    TARGET_URL="$NODE2_URL"
  fi
  (
    curl -s -D "$TMP_DIR/checkout_$i.hdr" -b "$CUST_COOKIES" -o "$TMP_DIR/checkout_$i.out" -w '%{http_code}' \
      -X POST "$TARGET_URL/checkout" \
      --data-urlencode "receiverName=Test Concurrent $i" \
      --data-urlencode "receiverPhone=0912345678" \
      --data-urlencode "shippingAddress=45 Lê Lợi, Đà Nẵng" \
      --data-urlencode "note=Concurrency test $i" > "$TMP_DIR/checkout_$i.code"
  ) &
  PIDS+=($!)
done

for pid in "${PIDS[@]}"; do
  wait "$pid"
done

SUCCESS_ORDERS=0
for i in $(seq 1 6); do
  if [[ "$(cat "$TMP_DIR/checkout_$i.code")" == "302" ]] && grep -qi '^Location: .*/orders?success=1' "$TMP_DIR/checkout_$i.hdr"; then
    SUCCESS_ORDERS=$((SUCCESS_ORDERS + 1))
  fi
done
REMAINING_STOCK="$(mysql_query "SELECT stock FROM products WHERE id = $TEST_PROD_ID;")"
DB_ORDERS_COUNT="$(mysql_query "SELECT COUNT(DISTINCT order_id) FROM order_items WHERE product_id = $TEST_PROD_ID;")"

assert_eq "$SUCCESS_ORDERS" "2" "Exactly 2 of 6 concurrent checkouts succeeded"
assert_eq "$DB_ORDERS_COUNT" "2" "Exactly 2 orders committed in DB"
assert_eq "$REMAINING_STOCK" "0" "Stock never goes negative (stock=0)"

echo "=== 7. Safe FK Delete Protection & Stock Restoration on CANCELLED ==="
DEL_FK_RESP="$(curl -s -b "$ADMIN_COOKIES" -X POST "$BASE_URL/admin" \
  -d "action=deleteProduct&productId=$TEST_PROD_ID")"
if echo "$DEL_FK_RESP" | grep -q "Không thể xóa sản phẩm"; then
  pass "Deleting ordered product returns friendly Vietnamese error (no 500)"
else
  fail "Deleting ordered product did not return friendly error"
fi

FIRST_ORDER_ID="$(mysql_query "SELECT order_id FROM order_items WHERE product_id = $TEST_PROD_ID ORDER BY order_id ASC LIMIT 1;")"
CANCEL_CODE="$(curl -s -b "$ADMIN_COOKIES" -o /dev/null -w '%{http_code}' \
  -X POST "$BASE_URL/admin" \
  -d "action=updateOrderStatus&orderId=$FIRST_ORDER_ID&status=CANCELLED")"
assert_eq "$CANCEL_CODE" "302" "Admin cancels order #$FIRST_ORDER_ID (302)"
RESTORED_STOCK="$(mysql_query "SELECT stock FROM products WHERE id = $TEST_PROD_ID;")"
assert_eq "$RESTORED_STOCK" "1" "Cancelling order automatically restored stock to 1"

REOPEN_CODE="$(curl -s -b "$ADMIN_COOKIES" -o /dev/null -w '%{http_code}' \
  -X POST "$BASE_URL/admin" \
  -d "action=updateOrderStatus&orderId=$FIRST_ORDER_ID&status=CONFIRMED")"
assert_eq "$REOPEN_CODE" "302" "Admin re-opens cancelled order #$FIRST_ORDER_ID to CONFIRMED (302)"
REDEDUCTED_STOCK="$(mysql_query "SELECT stock FROM products WHERE id = $TEST_PROD_ID;")"
assert_eq "$REDEDUCTED_STOCK" "0" "Re-opening cancelled order atomically re-deducted stock to 0"

# Cleanup test data from DB so seed state stays clean
mysql_query "DELETE FROM orders WHERE id IN (SELECT order_id FROM (SELECT DISTINCT order_id FROM order_items WHERE product_id = $TEST_PROD_ID) t);"
DEL_OK_CODE="$(curl -s -b "$ADMIN_COOKIES" -o /dev/null -w '%{http_code}' \
  -X POST "$BASE_URL/admin" \
  -d "action=deleteProduct&productId=$TEST_PROD_ID")"
assert_eq "$DEL_OK_CODE" "302" "Admin deletes unreferenced test product cleanly"

echo "=== 8. Connection Pool Leak Check (activeConnections == 0) ==="
M1="$(curl -s "$NODE1_URL/api/system/metrics")"
M2="$(curl -s "$NODE2_URL/api/system/metrics")"
if echo "$M1" | grep -q '"activeConnections":0'; then
  pass "tomcat-node-1 has 0 activeConnections (no leak)"
else
  fail "tomcat-node-1 metrics: $M1"
fi
if echo "$M2" | grep -q '"activeConnections":0'; then
  pass "tomcat-node-2 has 0 activeConnections (no leak)"
else
  fail "tomcat-node-2 metrics: $M2"
fi

echo "========================================"
echo "SUMMARY: PASS=$PASS_COUNT, FAIL=$FAIL_COUNT"
echo "========================================"
[[ "$FAIL_COUNT" -eq 0 ]]
