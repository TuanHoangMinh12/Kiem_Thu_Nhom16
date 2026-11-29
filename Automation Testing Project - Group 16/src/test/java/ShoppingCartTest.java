import org.junit.Test;
import org.junit.Assume;
import org.openqa.selenium.By;
import org.openqa.selenium.Keys;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;

import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.Assert.*;

/** Shopping-cart checks mapped to Shopping Cart test cases 01–30 in the Group 16 workbook. */
public class ShoppingCartTest extends HoangMinhTuan_KicapBaseTest_21130600_ASM8 {
    private static final String CART_URL = BASE + "/cart";
    private static final By QUANTITY = By.cssSelector(
            ".kicap-cart__items > .kicap-cart__item .kicap-cart__item-qty b," +
            ".kicap-cart__items > .kicap-cart__item input[name='Lines']," +
            "input[name*='quantity'],input[name*='updates'],input[name='qty'],input[type='number']");
    private static final By EDITABLE_QUANTITY = By.cssSelector(
            ".kicap-cart__items > .kicap-cart__item input[name='Lines']:not([disabled])," +
            ".kicap-cart__items > .kicap-cart__item input[name*='quantity']:not([disabled])," +
            ".kicap-cart__items > .kicap-cart__item input[type='number']:not([disabled])");
    private static final String CART_LINES_SELECTOR = ".kicap-cart__items > .kicap-cart__item";
    private static final By CART_LINES = By.cssSelector(CART_LINES_SELECTOR);
    private static final By REMOVE = By.cssSelector(
            ".kicap-cart__items > .kicap-cart__item .kicap-cart__item-remove," +
            ".kicap-cart__items > .kicap-cart__item a[href*='/cart/change'][aria-label*='Xóa']," +
            "a[href*='/cart/change'],a[href*='quantity=0'],button[name='remove'],[data-cart-remove]");

    private String availableUrl() { return config("availableProductUrl", PRODUCT); }
    private String secondAvailableUrl() { return fixture("secondAvailableProductUrl"); }
    private String preorderUrl() { return config("preorderUrl", PREORDER); }
    private String soldOutUrl() { return fixture("soldOutProductUrl"); }
    private String saleUrl() { return fixture("saleProductUrl"); }

    private void cartPage() {
        open(CART_URL);
        wait.until(d -> !visible(CART_LINES).isEmpty() || isCartEmptyText(body()));
    }

    private void dismissSafetyNoticeIfPresent() {
        WebElement notice = maybe(By.xpath("//button[contains(normalize-space(.),'Tôi đã hiểu, tiếp tục mua sắm') or contains(normalize-space(.),'Tôi đã hiểu, tiếp tục thanh toán')]"),
                By.cssSelector("button[aria-label='Đóng thông báo an toàn'],.safety-modal button.close"));
        if (notice != null) click(notice);
    }

    private void addProduct(String url) {
        product(url);
        selectAvailableVariantIfNeeded();
        assertTrue("Sản phẩm fixture không có nút mua khả dụng: " + url, availableToAdd());
        addToCart();
    }

    private void selectAvailableVariantIfNeeded() {
        List<WebElement> variants = options();
        if (variants.isEmpty()) return;
        if (hasSelectedOptionInDom() && availableToAdd()) return;
        for (int i = 0; i < variants.size(); i++) {
            chooseOption(i);
            if (availableToAdd() && !body().toLowerCase(Locale.ROOT).contains("vui lòng chọn phiên bản")) return;
        }
    }

    private void addDefaultAvailable() { addAvailableFixture(); }

    private List<WebElement> quantityFields() { return visible(QUANTITY); }

    private String firstQuantity() {
        List<WebElement> fields = quantityFields();
        assertFalse("Không tìm thấy ô số lượng trong giỏ", fields.isEmpty());
        WebElement field = fields.get(0);
        String value = field.getTagName().equalsIgnoreCase("input") ? attr(field, "value") : field.getText().trim();
        return value.replaceAll("[^0-9]", "");
    }

    private void submitQuantity(String value) {
        WebElement field = maybe(EDITABLE_QUANTITY);
        Assume.assumeTrue("KICAP hiện hiển thị số lượng dạng chỉ đọc với nút +/-; testcase nhập trực tiếp không áp dụng.", field != null);
        field.clear();
        field.sendKeys(value);
        field.sendKeys(Keys.ENTER);
        pauseAfterAction();
    }

    private void clickQuantityButton(boolean increase) {
        String sign = increase ? "+" : "-";
        WebElement button = maybe(
                By.cssSelector(increase
                        ? ".kicap-cart__items > .kicap-cart__item .kicap-cart__qty-btn[aria-label^='Tăng'],button.btn-plus,[data-quantity-plus]"
                        : ".kicap-cart__items > .kicap-cart__item .kicap-cart__qty-btn[aria-label^='Giảm'],button.btn-minus,[data-quantity-minus]"),
                By.xpath("//button[normalize-space(.)='" + sign + "' or normalize-space(.)='−' or @aria-label='" + (increase ? "Increase quantity" : "Decrease quantity") + "']"));
        assertNotNull("Không tìm thấy nút điều chỉnh số lượng " + sign, button);
        click(button);
    }

    private String productName() {
        product(availableUrl());
        return title();
    }

    private String firstLineText() {
        List<WebElement> lines = visible(CART_LINES);
        return lines.isEmpty() ? body() : lines.get(0).getText();
    }

    private int cartLineCount() {
        List<WebElement> lines = visible(CART_LINES);
        if (!lines.isEmpty()) return lines.size();
        int quantities = quantityFields().size();
        return quantities > 0 ? quantities : visible(REMOVE).size();
    }

    private WebElement checkoutControl() {
        return maybe(By.cssSelector(".kicap-cart__checkout,a[href='/checkout'],button[name='checkout'],input[name='checkout'],a[href*='/checkout']"),
                By.xpath("//button[contains(normalize-space(.),'Thanh toán') or contains(normalize-space(.),'Tiến hành')]|//a[contains(normalize-space(.),'Thanh toán') or contains(normalize-space(.),'Tiến hành')]"));
    }

    private void removeFirstLine() {
        List<WebElement> controls = visible(REMOVE);
        assertFalse("Không tìm thấy nút xóa sản phẩm", controls.isEmpty());
        int before = cartLineCount();
        click(controls.get(0));
        wait.until(d -> cartLineCount() < before || isCartEmptyText(body()));
    }

    private void removeLineContaining(String productName) {
        List<WebElement> lines = visible(CART_LINES);
        WebElement target = lines.stream().filter(line -> line.getText().contains(productName)).findFirst()
                .orElseThrow(() -> new AssertionError("Không tìm thấy dòng sản phẩm cần xóa: " + productName));
        int before = lines.size();
        WebElement remove = target.findElement(REMOVE);
        click(remove);
        wait.until(d -> cartLineCount() < before || isCartEmptyText(body()));
    }

    private boolean isCartEmptyText(String text) {
        String normalized = text.toLowerCase(Locale.ROOT);
        return normalized.contains("giỏ hàng đang trống") || normalized.contains("giỏ hàng trống") || normalized.contains("chưa có sản phẩm")
                || normalized.contains("your cart is empty");
    }

    private int cartCountBadge() {
        WebElement badge = maybe(By.cssSelector(".kicap-site-header__cart-badge,.count_item_pr,[data-cart-count],.cart-count,#cart-count,[class*='cart-count']"));
        if (badge == null) return -1;
        String value = badge.getText().replaceAll("[^0-9]", "");
        if (value.isEmpty()) value = attr(badge, "data-cart-count").replaceAll("[^0-9]", "");
        return value.isEmpty() ? -1 : Integer.parseInt(value);
    }

    private long amount(String text) {
        Matcher matcher = Pattern.compile("(?i)(\\d[\\d.,]*)\\s*(?:₫|đ|VND)").matcher(text);
        long result = -1;
        while (matcher.find()) result = Long.parseLong(matcher.group(1).replaceAll("[^0-9]", ""));
        assertTrue("Không đọc được giá tiền: " + text, result >= 0);
        return result;
    }

    private long lineAmount(int index) {
        List<WebElement> lines = visible(CART_LINES);
        assertTrue("Không tìm thấy dòng giỏ hàng thứ " + (index + 1), lines.size() > index);
        return amount(lines.get(index).getText());
    }

    private long totalAmount() {
        Matcher matcher = Pattern.compile("(?is)(?:Tổng cộng|Total)\\s*([\\d.,]+)\\s*(?:₫|đ|VND)").matcher(body());
        assertTrue("Không đọc được tổng tiền giỏ hàng", matcher.find());
        return Long.parseLong(matcher.group(1).replaceAll("[^0-9]", ""));
    }

    private long productPageAmount() {
        return amount(price().getText());
    }

    private void awaitQuantity(String expected) {
        wait.until(d -> expected.equals(firstQuantity()));
    }

    private void assertNoErrorPage() {
        String text = body().toLowerCase(Locale.ROOT);
        assertFalse("Trang giỏ báo lỗi hệ thống", text.contains("internal server error")
                || text.contains("application error") || text.contains("500 error"));
    }

    /** KICAP's current product page uses an icon-only add button, separate from “Mua ngay”. */
    @Override protected WebElement addButton() {
        return required(By.cssSelector("button[data-role='addtocart'],button.add_to_cart[aria-label*='Thêm vào giỏ hàng']"),
                By.xpath("//button[contains(normalize-space(.),'Thêm vào giỏ hàng')]"));
    }

    @Override protected boolean availableToAdd() {
        WebElement button = maybe(By.cssSelector("button[data-role='addtocart'],button.add_to_cart[aria-label*='Thêm vào giỏ hàng']"),
                By.xpath("//button[contains(normalize-space(.),'Thêm vào giỏ hàng')]"));
        return button != null && button.isEnabled();
    }

    @Override protected void addToCart() {
        click(addButton());
        dismissSafetyNoticeIfPresent();
        wait.until(d -> d.getCurrentUrl().contains("/cart") || d.getCurrentUrl().contains("/checkout")
                || displayed(By.cssSelector("#popup-cart,[role='dialog'],.cart-notification,.cart-drawer.open"))
                || body().toLowerCase(Locale.ROOT).contains("thêm vào giỏ hàng thành công"));
    }

    @Test public void shoppingCart01_emptyCartFromHeader() {
        open(BASE);
        WebElement cartLink = required(By.cssSelector("a[href='/cart'],a[href*='/cart']"));
        assertTrue("Biểu tượng giỏ hàng không hiển thị", cartLink.isDisplayed());
        click(cartLink);
        wait.until(ExpectedConditions.urlContains("/cart"));
        assertTrue("Không thấy trạng thái giỏ hàng trống", isCartEmptyText(body()));
        assertTrue("Badge giỏ trống phải ẩn hoặc bằng 0", cartCountBadge() <= 0);
        WebElement checkout = checkoutControl();
        assertTrue("Giỏ trống không được có nút thanh toán hoạt động", checkout == null || !checkout.isEnabled());
        assertFalse("Thiếu liên kết quay lại mua sắm", visible(By.cssSelector("a[href*='/collections/'],a[href='/']")).isEmpty());
    }

    @Test public void shoppingCart02_populatedCartLayout() {
        addDefaultAvailable(); cartPage();
        assertTrue("Dòng hàng thiếu ảnh sản phẩm", !visible(By.cssSelector(CART_LINES_SELECTOR + " img")).isEmpty());
        assertFalse("Giỏ không có sản phẩm", quantityFields().isEmpty());
        assertTrue("Dòng hàng thiếu tên sản phẩm", !firstLineText().trim().isEmpty());
        assertTrue("Dòng hàng thiếu thành tiền", lineAmount(0) >= 0);
        assertTrue("Thiếu tổng tiền", totalAmount() >= 0);
        assertTrue("Thiếu nút xóa", !visible(REMOVE).isEmpty());
        assertNotNull("Thiếu nút thanh toán", checkoutControl());
    }

    @Test public void shoppingCart03_productDetailsMatchProductPage() {
        product(availableUrl());
        String expectedName = title();
        assertTrue("Fixture SP_A phải có phiên bản V1", !options().isEmpty());
        String expectedVariant = chooseOption(0);
        long expectedPrice = productPageAmount();
        assertTrue("Fixture SP_A không mua được", availableToAdd());
        addToCart(); cartPage();
        assertTrue("Tên sản phẩm trong giỏ không khớp trang chi tiết", body().contains(expectedName));
        assertTrue("Dòng hàng thiếu ảnh sản phẩm", !visible(By.cssSelector(CART_LINES_SELECTOR + " img")).isEmpty());
        assertTrue("Phiên bản V1 không xuất hiện trong dòng hàng: " + expectedVariant,
                expectedVariant.isBlank() || firstLineText().toLowerCase(Locale.ROOT).contains(expectedVariant.toLowerCase(Locale.ROOT)));
        assertEquals("Số lượng ban đầu phải bằng 1", "1", firstQuantity());
        assertEquals("Đơn giá/thành tiền phải khớp giá V1", expectedPrice, lineAmount(0));
        assertEquals("Tổng tiền giỏ phải bằng đơn giá khi SL=1", expectedPrice, totalAmount());
    }

    @Test public void shoppingCart04_addAvailableProductShowsConfirmation() {
        addProduct(availableUrl());
        assertTrue("Không thấy popup xác nhận thêm sản phẩm", displayed(By.cssSelector("#popup-cart,[role='dialog'],.cart-notification,.cart-drawer.open"))
                || body().toLowerCase(Locale.ROOT).contains("thành công"));
        assertNotNull("Popup thiếu nút tiếp tục mua hàng", maybe(By.xpath("//*[self::a or self::button][contains(normalize-space(.),'Tiếp tục mua hàng') or contains(normalize-space(.),'Continue shopping')]")));
        assertNotNull("Popup thiếu nút kiểm tra giỏ hàng", maybe(By.xpath("//*[self::a or self::button][contains(normalize-space(.),'Kiểm tra giỏ hàng') or contains(normalize-space(.),'Xem giỏ hàng') or contains(normalize-space(.),'View cart')]")));
        wait.until(d -> cartCountBadge() == 1);
        assertEquals("Badge giỏ sau khi thêm một sản phẩm phải là 1", 1, cartCountBadge());
    }

    @Test public void shoppingCart05_continueShoppingClosesConfirmation() {
        addProduct(availableUrl());
        WebElement continueButton = maybe(By.xpath("//*[self::a or self::button][contains(normalize-space(.),'Tiếp tục mua hàng') or contains(normalize-space(.),'Continue shopping')]"));
        assertNotNull("Popup thêm giỏ không có nút tiếp tục mua hàng", continueButton);
        click(continueButton);
        wait.until(d -> !displayed(By.cssSelector("#popup-cart,[role='dialog'],.cart-notification,.cart-drawer.open")));
        assertTrue("Sau khi tiếp tục mua hàng phải ở lại trang sản phẩm", driver.getCurrentUrl().contains(availableUrl()));
        assertEquals("Badge phải vẫn là 1 sau khi đóng popup", 1, cartCountBadge());
    }

    @Test public void shoppingCart06_viewCartFromConfirmation() {
        product(availableUrl());
        String expectedProduct = title();
        addProduct(availableUrl());
        WebElement viewCart = maybe(By.xpath("//*[self::a or self::button][contains(normalize-space(.),'Kiểm tra giỏ hàng') or contains(normalize-space(.),'Xem giỏ hàng') or contains(normalize-space(.),'View cart')]"));
        if (viewCart != null) {
            click(viewCart);
            wait.until(ExpectedConditions.urlContains("/cart"));
            assertTrue("Sản phẩm vừa thêm không hiển thị trong giỏ", body().contains(expectedProduct));
        } else fail("Popup không có nút [Kiểm tra giỏ hàng] như testcase yêu cầu");
    }

    @Test public void shoppingCart07_addSelectedVariant() {
        product(availableUrl());
        assertTrue("Fixture SP_A phải có nhiều phiên bản", options().size() >= 2);
        String selected = chooseOption(1);
        long selectedPrice = productPageAmount();
        addToCart(); cartPage();
        assertTrue("Giỏ không hiển thị phiên bản đã chọn: " + selected,
                selected.isBlank() || body().toLowerCase(Locale.ROOT).contains(selected.toLowerCase(Locale.ROOT)));
        assertEquals("Đơn giá trong giỏ phải là giá của V2", selectedPrice, lineAmount(0));
    }

    @Test public void shoppingCart08_sameProductAndVariantMergeQuantity() {
        product(availableUrl());
        assertTrue("Fixture SP_A cần có V1 và V2", options().size() >= 2);
        chooseOption(0);
        long unitPrice = productPageAmount();
        addToCart();
        if (!driver.getCurrentUrl().contains("/products/")) open(availableUrl());
        chooseOption(0);
        addToCart(); cartPage();
        assertEquals("Cùng phiên bản phải gộp thành một dòng", 1, cartLineCount());
        assertEquals("Số lượng sau hai lần thêm phải bằng 2", "2", firstQuantity());
        assertEquals("Thành tiền phải bằng 2 x đơn giá", unitPrice * 2, lineAmount(0));
        assertEquals("Tổng tiền phải bằng thành tiền dòng hàng", unitPrice * 2, totalAmount());
    }

    @Test public void shoppingCart09_sameProductDifferentVariantsCreateSeparateLines() {
        product(availableUrl());
        assertTrue("Fixture SP_A phải có ít nhất hai phiên bản", options().size() >= 2);
        String firstVariant = chooseOption(0); long firstPrice = productPageAmount(); addToCart(); open(availableUrl());
        String secondVariant = chooseOption(1); long secondPrice = productPageAmount(); addToCart(); cartPage();
        assertEquals("Hai phiên bản khác nhau phải tạo hai dòng", 2, cartLineCount());
        assertTrue("Thiếu phiên bản thứ nhất: " + firstVariant,
                firstVariant.isBlank() || body().toLowerCase(Locale.ROOT).contains(firstVariant.toLowerCase(Locale.ROOT)));
        assertTrue("Thiếu phiên bản thứ hai: " + secondVariant,
                secondVariant.isBlank() || body().toLowerCase(Locale.ROOT).contains(secondVariant.toLowerCase(Locale.ROOT)));
        assertEquals("Tổng tiền phải bằng giá V1 + giá V2", firstPrice + secondPrice, totalAmount());
    }

    @Test public void shoppingCart10_addTwoDifferentProducts() {
        addProduct(availableUrl());
        addProduct(secondAvailableUrl());
        cartPage();
        assertEquals("Giỏ phải có hai dòng sản phẩm", 2, cartLineCount());
        assertEquals("Badge phải phản ánh hai sản phẩm", 2, cartCountBadge());
        assertEquals("Tổng tiền phải bằng tổng thành tiền của hai dòng", lineAmount(0) + lineAmount(1), totalAmount());
    }

    @Test public void shoppingCart11_soldOutProductCannotBeAdded() {
        open(BASE); dismissSafetyNoticeIfPresent();
        product(soldOutUrl());
        assertFalse("Sản phẩm hết hàng vẫn có nút mua đang hoạt động", availableToAdd());
        cartPage();
        assertTrue("Sản phẩm hết hàng không được tự thêm vào giỏ", isCartEmptyText(body()));
    }

    @Test public void shoppingCart12_preorderProductCanBeAdded() {
        product(preorderUrl());
        String preorderName = title();
        selectAvailableVariantIfNeeded();
        assertTrue("Fixture pre-order không có nút mua khả dụng", availableToAdd());
        addToCart(); cartPage();
        assertTrue("Sản phẩm pre-order không xuất hiện trong giỏ", body().contains(preorderName)
                || body().toLowerCase(Locale.ROOT).contains("pre-order"));
        assertEquals("Số lượng pre-order ban đầu phải bằng 1", "1", firstQuantity());
    }

    @Test public void shoppingCart13_guestCanAddToCart() {
        open(BASE);
        addAvailableFixture(); cartPage();
        assertFalse("Khách chưa đăng nhập vẫn phải thêm được hàng", isCartEmptyText(body()));
        assertFalse("Không được chuyển sang trang đăng nhập khi thêm giỏ", driver.getCurrentUrl().contains("/account/login"));
    }

    @Test public void shoppingCart14_increaseQuantityWithPlus() {
        addAvailableFixture(); cartPage(); long unit = lineAmount(0); clickQuantityButton(true); awaitQuantity("2");
        assertEquals("Nhấn [+] phải tăng số lượng lên 2", "2", firstQuantity());
        assertEquals("Thành tiền ở SL=2 sai", unit * 2, lineAmount(0));
        assertEquals("Tổng tiền chưa cập nhật ở SL=2", unit * 2, totalAmount());
        clickQuantityButton(true);
        awaitQuantity("3");
        assertEquals("Nhấn [+] lần hai phải tăng số lượng lên 3", "3", firstQuantity());
        assertEquals("Thành tiền ở SL=3 sai", unit * 3, lineAmount(0));
        assertEquals("Tổng tiền chưa cập nhật ở SL=3", unit * 3, totalAmount());
        assertEquals("Badge phải theo số lượng 3", 3, cartCountBadge());
    }

    @Test public void shoppingCart15_decreaseQuantityWithMinus() {
        addAvailableFixture(); cartPage(); long unit = lineAmount(0); clickQuantityButton(true); awaitQuantity("2");
        clickQuantityButton(true); awaitQuantity("3");
        clickQuantityButton(false);
        awaitQuantity("2");
        assertEquals("Giảm từ 3 phải còn 2", "2", firstQuantity());
        assertEquals("Thành tiền ở SL=2 sai", unit * 2, lineAmount(0));
        assertEquals("Tổng tiền chưa cập nhật ở SL=2", unit * 2, totalAmount());
    }

    @Test public void shoppingCart16_decreaseAtMinimumQuantity() {
        addAvailableFixture(); cartPage(); clickQuantityButton(false);
        wait.until(d -> isCartEmptyText(body()) || (!quantityFields().isEmpty() && Integer.parseInt(firstQuantity()) >= 1));
        assertTrue("Số lượng không được giảm xuống số âm", quantityFields().isEmpty()
                || Integer.parseInt(firstQuantity()) >= 1 || isCartEmptyText(body()));
    }

    @Test public void shoppingCart17_enterValidQuantity() {
        addAvailableFixture(); cartPage(); long unit = lineAmount(0); submitQuantity("5"); awaitQuantity("5");
        assertEquals("Số lượng hợp lệ 5 không được cập nhật", "5", firstQuantity());
        assertEquals("Thành tiền phải bằng 5 x đơn giá", unit * 5, lineAmount(0));
        assertEquals("Tổng tiền phải cập nhật theo SL=5", unit * 5, totalAmount());
    }

    @Test public void shoppingCart18_zeroQuantityIsHandledSafely() {
        addAvailableFixture(); cartPage(); submitQuantity("0");
        boolean removed = quantityFields().isEmpty() && isCartEmptyText(body());
        boolean retained = !quantityFields().isEmpty() && Integer.parseInt(firstQuantity()) >= 1;
        assertTrue("SL=0 phải được chuẩn hóa hoặc xóa khỏi giỏ", removed || retained);
        if (retained) assertTrue("Tổng tiền âm sau khi nhập SL=0", totalAmount() >= 0);
    }

    @Test public void shoppingCart19_negativeQuantityIsRejected() {
        addAvailableFixture(); cartPage(); submitQuantity("-1");
        assertFalse("Nhập số âm không được xóa sản phẩm khỏi giỏ", quantityFields().isEmpty() || isCartEmptyText(body()));
        assertTrue("Số lượng âm không được giữ trong giỏ", Integer.parseInt(firstQuantity()) >= 1);
        assertTrue("Tổng tiền không được âm", totalAmount() >= 0);
    }

    @Test public void shoppingCart20_textQuantityIsRejected() {
        addAvailableFixture(); cartPage(); submitQuantity("abc");
        assertEquals("Nhập chữ phải giữ số lượng hợp lệ cũ = 1", "1", firstQuantity());
        assertNoErrorPage();
    }

    @Test public void shoppingCart21_decimalQuantityIsRejected() {
        addAvailableFixture(); cartPage(); long unit = lineAmount(0); submitQuantity("1.5");
        String quantity = firstQuantity();
        assertTrue("Số lượng phải được làm tròn/giữ thành số nguyên", quantity.matches("\\d+"));
        assertEquals("Thành tiền phải khớp số lượng nguyên", unit * Long.parseLong(quantity), lineAmount(0));
        assertNoErrorPage();
    }

    @Test public void shoppingCart22_quantityAboveStockIsHandled() {
        addAvailableFixture(); cartPage(); submitQuantity("9999");
        String text = body().toLowerCase(Locale.ROOT);
        assertTrue("Số lượng vượt tồn kho phải bị giới hạn hoặc có thông báo", !firstQuantity().equals("9999") || text.contains("tồn kho") || text.contains("stock")
                || text.contains("tối đa") || text.contains("maximum"));
        assertNoErrorPage();
    }

    @Test public void shoppingCart23_removeOneProductFromMultipleLines() {
        product(availableUrl()); String productA = title();
        addProduct(availableUrl());
        product(secondAvailableUrl()); String productB = title();
        addProduct(secondAvailableUrl()); cartPage();
        assertEquals(2, cartLineCount());
        long productBAmount = visible(CART_LINES).stream().filter(line -> line.getText().contains(productB))
                .mapToLong(line -> amount(line.getText())).findFirst().orElseThrow();
        removeLineContaining(productA);
        assertEquals("Xóa một dòng chỉ được để lại một sản phẩm", 1, cartLineCount());
        assertFalse("Không được xóa hết cả hai sản phẩm", isCartEmptyText(body()));
        assertFalse("SP_A vẫn còn sau khi xóa", body().contains(productA));
        assertTrue("SP_B phải còn trong giỏ", body().contains(productB));
        assertEquals("Tổng tiền phải bằng thành tiền SP_B", productBAmount, totalAmount());
        assertEquals("Badge phải còn 1 sản phẩm", 1, cartCountBadge());
    }

    @Test public void shoppingCart24_removeLastProductEmptiesCart() {
        addAvailableFixture(); cartPage(); removeFirstLine();
        assertTrue("Xóa dòng cuối phải hiển thị giỏ trống", isCartEmptyText(body()));
        WebElement checkout = checkoutControl();
        assertTrue("Không được thanh toán khi giỏ trống", checkout == null || !checkout.isEnabled());
        assertTrue("Badge giỏ phải về 0 hoặc biến mất", cartCountBadge() <= 0);
    }

    @Test public void shoppingCart25_discountedProductTotalsUseSalePrice() {
        open(BASE); dismissSafetyNoticeIfPresent();
        product(saleUrl()); String saleName = title(); long saleUnit = productPageAmount();
        addToCart(); cartPage();
        clickQuantityButton(true); awaitQuantity("2");
        long saleLine = lineAmount(0);
        assertEquals("Thành tiền SP_E phải dùng giá sau giảm x 2", saleUnit * 2, saleLine);
        product(availableUrl()); String regularName = title(); long regularUnit = productPageAmount();
        assertTrue("SP_A không mua được", availableToAdd()); addToCart(); cartPage();
        List<WebElement> lines = visible(CART_LINES);
        WebElement saleLineElement = lines.stream().filter(line -> line.getText().contains(saleName)).findFirst()
                .orElseThrow(() -> new AssertionError("Không còn SP_E giảm giá trong giỏ"));
        WebElement regularLineElement = lines.stream().filter(line -> line.getText().contains(regularName)).findFirst()
                .orElseThrow(() -> new AssertionError("Thiếu SP_A giá thường trong giỏ"));
        assertEquals("Thành tiền SP_E không đúng giá ưu đãi", saleUnit * 2, amount(saleLineElement.getText()));
        assertEquals("Thành tiền SP_A không đúng giá thường", regularUnit, amount(regularLineElement.getText()));
        assertEquals("Tổng phải bằng 2 x giá sale + giá SP_A", saleUnit * 2 + regularUnit, totalAmount());
    }

    @Test public void shoppingCart26_cartPersistsAfterReload() {
        addAvailableFixture(); cartPage();
        clickQuantityButton(true); awaitQuantity("2");
        long totalBefore = totalAmount();
        driver.navigate().refresh(); wait.until(ExpectedConditions.presenceOfElementLocated(QUANTITY));
        assertEquals("Giỏ phải giữ số lượng 2 sau khi tải lại", "2", firstQuantity());
        assertEquals("Tổng tiền thay đổi sau reload", totalBefore, totalAmount());
    }

    @Test public void shoppingCart27_cartPersistsInNewTab() {
        product(availableUrl());
        String expectedProduct = title();
        addAvailableFixture(); cartPage(); clickQuantityButton(true); awaitQuantity("2");
        driver.switchTo().newWindow(org.openqa.selenium.WindowType.TAB);
        open(CART_URL);
        wait.until(d -> body().contains(expectedProduct));
        String cart = body();
        assertTrue("Sản phẩm không còn trong giỏ ở tab mới: " + expectedProduct, cart.contains(expectedProduct));
        assertEquals("Số lượng SP_A phải là 2 trong tab mới", "2", firstQuantity());
        assertTrue("Tổng số lượng giỏ phải hiển thị 2", cart.matches("(?s).*2\\s+sản phẩm.*"));
    }

    @Test public void shoppingCart28_headerCartCountIsSynchronized() {
        addProduct(availableUrl()); wait.until(d -> cartCountBadge() == 1);
        assertEquals("Badge sau khi thêm SP_A phải là 1", 1, cartCountBadge());
        product(secondAvailableUrl()); String productB = title(); addProduct(secondAvailableUrl());
        wait.until(d -> cartCountBadge() == 2);
        assertEquals("Badge sau khi thêm SP_B phải là 2", 2, cartCountBadge());
        cartPage(); clickQuantityButton(true); awaitQuantity("2"); clickQuantityButton(true); awaitQuantity("3");
        assertEquals("Badge sau khi tăng SP_A lên 3 phải là 4", 4, cartCountBadge());
        removeLineContaining(productB);
        wait.until(d -> cartCountBadge() == 3);
        assertEquals("Badge sau khi xóa SP_B phải là 3", 3, cartCountBadge());
    }

    @Test public void shoppingCart29_checkoutControlEnabledWithProduct() {
        product(availableUrl()); String productName = title(); addAvailableFixture(); cartPage();
        long expectedTotal = totalAmount();
        WebElement checkout = checkoutControl();
        assertNotNull("Giỏ có sản phẩm nhưng thiếu nút thanh toán", checkout);
        assertTrue("Nút thanh toán phải hoạt động khi giỏ có sản phẩm", checkout.isEnabled());
        click(checkout);
        wait.until(d -> d.getCurrentUrl().contains("/checkout"));
        assertTrue("Checkout không hiển thị SP_A", body().contains(productName));
        assertTrue("Checkout thiếu thông tin tiền hàng", body().matches("(?s).*(Tổng|Tạm tính|Total|Subtotal).*"));
        assertEquals("Tổng checkout không khớp giỏ", expectedTotal, amount(body()));
    }

    @Test public void shoppingCart30_emptyCartCannotProceedToCheckout() {
        open(BASE + "/checkout");
        assertTrue("Checkout trực tiếp với giỏ trống phải bị chặn hoặc báo giỏ trống",
                !driver.getCurrentUrl().contains("/checkout") || isCartEmptyText(body())
                        || body().toLowerCase(Locale.ROOT).contains("cart is empty"));
        cartPage();
        assertTrue("Test yêu cầu giỏ hàng trống", isCartEmptyText(body()));
        WebElement checkout = checkoutControl();
        assertTrue("Giỏ hàng trống không được thanh toán", checkout == null || !checkout.isEnabled());
        if (checkout != null && checkout.isEnabled()) {
            click(checkout);
            assertFalse("Không được chuyển sang checkout với giỏ trống", driver.getCurrentUrl().contains("/checkout"));
        }
    }
}
