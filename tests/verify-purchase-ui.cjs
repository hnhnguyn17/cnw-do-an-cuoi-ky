// Read-only browser checks. Preconditions and environment variables are in QA_FRONTEND.md.
const assert = require("node:assert/strict");
const { chromium } = require("playwright");

async function openView(page, base, route) {
    const url = new URL(route, base);
    const response = await page.goto(url.href);
    assert.equal(response?.status(), 200, route);
    assert.equal(new URL(page.url()).pathname, url.pathname, "Unexpected redirect from " + route);
    assert.equal(await page.locator("main h1").count(), 1);
    assert.ok(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth), "Page overflow: " + route);
    assert.ok(await page.locator("main input:not([type=hidden]), main select, main textarea").evaluateAll(
        fields => fields.every(field => field.labels.length > 0)
    ), "Unlabelled field on " + route);
}

async function checkCheckout(page, base) {
    await openView(page, base, "checkout");
    const form = page.locator('main form[method="post"]');
    assert.equal(await form.evaluate(el => el.action), new URL("checkout", base).href);
    assert.deepEqual(await form.evaluate(el => Array.from(new FormData(el).keys()).sort()),
        ["note", "receiverName", "receiverPhone", "shippingAddress"]);
    assert.ok(await page.locator(".receipt-lines li").count() > 0, "Customer fixture needs a populated cart");
    assert.match(await page.locator(".receipt-total").innerText(), /₫/);
    await form.locator('[name="receiverPhone"]').fill("");
    assert.equal(await form.evaluate(el => el.checkValidity()), false);
}

async function checkOrders(page, base) {
    await openView(page, base, "orders");
    const order = page.locator(".order-list article").first();
    assert.ok(await order.count(), "Customer fixture needs an existing order");
    assert.ok(await order.locator(".status-badge").innerText());
    assert.ok(await order.locator(".receipt-lines li").count() > 0);
    assert.match(await order.locator(".receipt-total").innerText(), /₫/);
}

async function checkAdmin(page, base) {
    await openView(page, base, "admin");
    const product = page.locator("details.admin-product").first();
    await product.locator("summary").focus();
    await page.keyboard.press("Enter");
    assert.equal(await product.evaluate(el => el.open), true);
    assert.ok(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth));
    const form = product.locator("form.admin-product-form");
    assert.equal(await form.getByLabel("Tên sản phẩm", { exact: true }).count(), 1);
    assert.equal(await form.getByLabel("Giá bán (VNĐ)", { exact: true }).count(), 1);
    const fields = await form.evaluate(el => Object.fromEntries(new FormData(el)));
    assert.equal(fields.action, "updateProduct");
    assert.ok(Number(fields.productId) > 0 && Number(fields.categoryId) > 0 && Number(fields.price) > 0);
    assert.ok(fields.name.trim());
    assert.equal(await product.locator("form.delete-product [name=productId]").inputValue(), fields.productId);
    assert.equal(await page.locator('main form input[value="createProduct"]').count(), 1);
    const status = page.locator(".admin-order select").first();
    assert.deepEqual(await status.locator("option").evaluateAll(options => options.map(o => o.value)),
        ["PENDING", "CONFIRMED", "SHIPPING", "DELIVERED", "CANCELLED"]);
    assert.ok(await status.inputValue());
    assert.ok(await page.locator('main form[method="post"]').evaluateAll(
        (forms, action) => forms.every(f => new URL(f.getAttribute("action"), document.baseURI).href === action), new URL("admin", base).href
    ));
}

async function checkMetrics(page, base) {
    const metricsURL = new URL("api/system/metrics", base).href;
    const result = page.waitForResponse(response => response.url() === metricsURL);
    await page.getByRole("button", { name: "Kiểm tra pool" }).click();
    const response = await result;
    assert.ok(response.ok());
    const { instanceId, connectionPool } = await response.json();
    assert.ok(instanceId && Number.isInteger(connectionPool.maxPoolSize));
    await page.waitForFunction(id => document.getElementById("metricsOutput").textContent.includes(id), instanceId);
}

async function run() {
    const { QA_BASE_URL, QA_CUSTOMER_STATE, QA_ADMIN_STATE } = process.env;
    assert.ok(QA_BASE_URL && QA_CUSTOMER_STATE && QA_ADMIN_STATE,
        "Set QA_BASE_URL, QA_CUSTOMER_STATE and QA_ADMIN_STATE for the local/staging dataset");
    const base = new URL(QA_BASE_URL.endsWith("/") ? QA_BASE_URL : QA_BASE_URL + "/");
    const browser = await chromium.launch({ channel: process.env.QA_BROWSER_CHANNEL || "chrome" });
    try {
        const customer = await browser.newContext({ storageState: QA_CUSTOMER_STATE });
        const admin = await browser.newContext({ storageState: QA_ADMIN_STATE });
        const buyerPage = await customer.newPage();
        const adminPage = await admin.newPage();
        for (const width of [320, 768, 1440]) {
            await buyerPage.setViewportSize({ width, height: 900 });
            await adminPage.setViewportSize({ width, height: 900 });
            await checkCheckout(buyerPage, base);
            await checkOrders(buyerPage, base);
            await checkAdmin(adminPage, base);
            await checkMetrics(adminPage, base);
            console.log("PASS " + width + " px: checkout, orders, admin, metrics");
        }
    } finally {
        await browser.close();
    }
}

run().catch(error => { console.error(error.message); process.exitCode = 1; });
