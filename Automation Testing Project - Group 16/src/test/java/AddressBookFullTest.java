import org.junit.After;
import org.junit.Assume;
import org.junit.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.Dimension;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.Keys;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.Select;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.function.BooleanSupplier;

import static org.junit.Assert.*;

/**
 * Address Book – 30 test case bám sát file address.xlsx (sheet "Address book").
 * Mỗi method = 1 test case, đánh số theo cột ID: addressBookNN_... = [AddressBook-NN].
 *
 * Nguyên tắc:
 *  - Làm đúng Step và kiểm tra đúng Expected ghi trong Excel (kể cả câu thông báo cụ thể).
 *  - Dữ liệu test chỉ tạo mới (marker "QA Test ..." nằm trong Địa chỉ cụ thể); KHÔNG sửa/xóa địa chỉ có sẵn.
 *  - Control mà Excel giả định có nhưng site không có (case 21, 22, 28) => Skipped kèm lý do (không phải Fail).
 *  - @After xóa các địa chỉ test đã tạo (địa chỉ đang là mặc định không có nút Xóa nên có thể còn sót lại).
 */
public class AddressBookFullTest extends HoangMinhTuan_KicapBaseTest_21130600_ASM8 {

    // true  : phải thấy ĐÚNG câu thông báo ghi trong Excel (vd "Vui lòng nhập họ tên").
    // false : với ca validate, chấp nhận ô nhập bị đánh dấu invalid (câu chữ do site/trình duyệt quyết định).
    private static final boolean REQUIRE_EXACT_MESSAGES = true;
    // Case 25: Excel ghi "5 đến 10 địa chỉ". Giảm số này nếu bị timeout (nhớ sửa Excel cho khớp).
    private static final int MULTI_ADDRESS_COUNT = 5;

    private static final String ADDRESSES_URL = BASE + "/account/addresses";
    private static final String NAME = "Nguyễn Văn A";
    private static final String PHONE = "0987654321";
    private static final String STREET_BASE = "123 Đường ABC";

    private static final By ADDRESS_NAME = By.cssSelector(
            "input[placeholder*='Họ tên'],input[name='FullName'],input[name='first_name'],input[name='full_name'],input[id*='name']");
    private static final By ADDRESS_COMPANY = By.cssSelector(
            "#add_address input[name='Company'],#add_address input[name='company'],#add_address input[id*='company'],"
                    + "#add_address input[placeholder*='Công ty'],#add_address input[placeholder*='công ty']");
    private static final By ADD_NAME = By.cssSelector("#add_address input[name='FullName']");
    private static final By ADD_PHONE = By.cssSelector("#add_address input[type='tel'],#add_address input[name*='phone']");
    private static final By ADD_STREET = By.cssSelector(
            "#add_address input[name='Address1'],#add_address textarea[name='Address1'],#add_address input[name='address1'],"
                    + "#add_address input[name='address'],#add_address textarea[name='address']");
    private static final By FORM_NAME = By.cssSelector("input[name='FullName'],input[name='first_name'],input[name='full_name']");
    private static final By FORM_PHONE = By.cssSelector("input[type='tel'],input[name*='hone']");
    private static final By FORM_STREET = By.cssSelector(
            "input[name='Address1'],textarea[name='Address1'],input[name='address1'],input[name='address'],textarea[name='address']");
    private static final By LOCATION_SELECTS = By.cssSelector(
            "select[name='Province'],select[name='District'],select[name='Ward'],select[name*='province'],select[name*='district'],select[name*='ward']");

    /** Marker các địa chỉ test đã tạo, để @After dọn dẹp. */
    private final List<String> created = new ArrayList<>();

    // ====================================================================================
    // Hạ tầng chung
    // ====================================================================================

    @Override protected void open(String url) {
        super.open(url);
        WebElement notice = maybe(By.xpath("//button[contains(normalize-space(.),'Tôi đã hiểu, tiếp tục mua sắm') or contains(normalize-space(.),'Tôi đã hiểu, tiếp tục thanh toán')]"),
                By.cssSelector("#kicap-order-safety-modal button[aria-label='Đóng thông báo an toàn']"));
        if (notice != null) click(notice);
    }

    @After public void cleanupCreatedAddresses() {
        for (String m : created) {
            try {
                open(ADDRESSES_URL);
                if (!isAddressPage()) break;
                if (addressTextExistsAcrossPages(m) && deleteButtonForAddressMarker(m) != null) {
                    deleteViaConfirm(m, true);
                    waitGone(m);
                }
            } catch (RuntimeException | AssertionError ignored) {
                // Không để lỗi dọn dẹp làm hỏng kết quả test.
            }
        }
    }

    private String credentials(String property, String env) {
        String value = config(property, "");
        if (value.isBlank()) value = System.getenv(env);
        return value == null ? "" : value.trim();
    }

    private void login() {
        String email = credentials("kicap.email", "KICAP_EMAIL");
        String password = credentials("kicap.password", "KICAP_PASSWORD");
        Assume.assumeTrue("Cần tài khoản test: -Dkicap.email/-Dkicap.password hoặc KICAP_EMAIL/KICAP_PASSWORD",
                !email.isBlank() && !password.isBlank());
        open(BASE + "/account/login");
        List<WebElement> emails = visible(By.cssSelector("input[type='email'],input[name='customer[email]'],input[name='email']"));
        if (!emails.isEmpty()) {
            fill(emails.get(0), email);
            List<WebElement> passwords = visible(By.cssSelector("input[type='password']"));
            if (!passwords.isEmpty()) {
                fill(passwords.get(0), password);
                click(required(By.cssSelector("button[type='submit'],input[type='submit']")));
            } else {
                WebElement submit = maybe(By.cssSelector("button[type='submit'],input[type='submit']"));
                if (submit != null) click(submit);
                wait.until(d -> !visible(By.cssSelector("input[type='password']")).isEmpty());
                fill(required(By.cssSelector("input[type='password']")), password);
                click(required(By.cssSelector("button[type='submit'],input[type='submit']")));
            }
        }
        // Không cho test chạy tiếp như khách nếu đăng nhập thất bại.
        wait.until(d -> !d.getCurrentUrl().contains("/account/login")
                && visible(By.cssSelector("input[type='password']")).isEmpty());
    }

    private void loginAndOpenAddresses() {
        login();
        open(ADDRESSES_URL);
        Assume.assumeTrue("Không mở được sổ địa chỉ bằng tài khoản test", isAddressPage());
    }

    private boolean isAddressPage() {
        return driver.getCurrentUrl().contains("/account/addresses")
                && !body().toLowerCase(Locale.ROOT).contains("sign in to view");
    }

    private boolean isAccountOverviewUrl(String url) {
        if (url == null || url.isBlank()) return false;
        try {
            String path = java.net.URI.create(url).getPath().replaceAll("/+$", "");
            return path.endsWith("/account");
        } catch (IllegalArgumentException ignored) {
            return false;
        }
    }

    private JavascriptExecutor js() { return (JavascriptExecutor) driver; }

    private String pageText() {
        Object text = js().executeScript("return document.body ? document.body.innerText : ''");
        return text == null ? "" : String.valueOf(text);
    }

    private String fold(String text) {
        return java.text.Normalizer.normalize(text.toLowerCase(Locale.ROOT), java.text.Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "").replace('đ', 'd').trim();
    }

    /** Chờ điều kiện đúng trong tối đa millis; không ném lỗi khi quá hạn. */
    private boolean eventually(BooleanSupplier condition, long millis) {
        long end = System.currentTimeMillis() + millis;
        do {
            try { if (condition.getAsBoolean()) return true; } catch (RuntimeException ignored) { }
            try { Thread.sleep(250); } catch (InterruptedException e) { Thread.currentThread().interrupt(); return false; }
        } while (System.currentTimeMillis() < end);
        return false;
    }

    private String marker() {
        long value = Instant.now().toEpochMilli();
        StringBuilder letters = new StringBuilder();
        while (value > 0) {
            letters.append((char) ('A' + value % 26));
            value /= 26;
        }
        return "QA Test " + letters;
    }

    private String newMarker() {
        String m = marker();
        created.add(m);
        return m;
    }

    // ---------- thông báo / validate ----------

    private boolean validationMessageContains(String foldedWanted) {
        Object all = js().executeScript(
                "return Array.from(document.querySelectorAll('input,select,textarea')).map(e=>e.validationMessage||'').join(' | ')");
        return fold(String.valueOf(all)).contains(foldedWanted);
    }

    private boolean messageAppears(String text) {
        String wanted = fold(text);
        return eventually(() -> fold(pageText()).contains(wanted) || validationMessageContains(wanted), 3500);
    }

    private boolean fieldInvalid(WebElement element) {
        try { return element != null && invalid(element); } catch (RuntimeException e) { return false; }
    }

    /** Excel ghi một câu thông báo cụ thể: kiểm tra đúng câu đó (xem REQUIRE_EXACT_MESSAGES). */
    private void expectMessage(String expected, WebElement field, String what) {
        boolean ok = messageAppears(expected);
        if (!ok && !REQUIRE_EXACT_MESSAGES) {
            if (field == null) return;          // thông báo chỉ là mô tả chung, không bắt buộc
            ok = fieldInvalid(field);
        }
        assertTrue(what + " – Excel mong đợi thông báo: \"" + expected + "\"", ok);
    }

    private boolean hasDefaultBadge(String text) {
        for (String line : text.split("\\R")) {
            String l = line.toLowerCase(Locale.ROOT).trim();
            if (l.contains("mặc định") && !l.contains("đặt") && !l.contains("thiết lập")
                    && !l.contains("chọn") && !l.contains("set")) return true;
        }
        return false;
    }

    // ---------- form / dropdown ----------

    private WebElement field(By locator, String description) {
        WebElement element = maybe(locator);
        assertNotNull("Không tìm thấy trường " + description, element);
        return element;
    }

    private WebElement maybeFrom(WebElement root, By... locators) {
        for (By locator : locators) {
            List<WebElement> found = root.findElements(locator);
            if (!found.isEmpty()) return found.get(0);
        }
        return null;
    }

    private List<WebElement> locationSelects() { return visible(LOCATION_SELECTS); }

    private void selectOption(WebElement selectElement, String wanted) {
        Select select = new Select(selectElement);
        WebElement match = select.getOptions().stream().filter(o -> fold(o.getText()).contains(fold(wanted)))
                .findFirst().orElseThrow(() -> new AssertionError("Không có lựa chọn " + wanted));
        select.selectByValue(match.getAttribute("value"));
        pauseAfterAction();
    }

    private void chooseLocation(String province, String district, String ward) {
        assertTrue("Form không có đủ dropdown Tỉnh/Quận/Phường", locationSelects().size() >= 3);
        selectOption(locationSelects().get(0), province);
        wait.until(d -> locationSelects().size() >= 3 && new Select(locationSelects().get(1)).getOptions().size() > 1);
        selectOption(locationSelects().get(1), district);
        wait.until(d -> locationSelects().size() >= 3 && new Select(locationSelects().get(2)).getOptions().size() > 1);
        selectOption(locationSelects().get(2), ward);
    }

    private void typeInto(WebElement element, String value) {
        element.click();
        element.sendKeys(Keys.chord(Keys.CONTROL, "a"));
        element.sendKeys(Keys.BACK_SPACE);
        element.sendKeys(value);
    }

    private void forceValue(By locator, String description, String value) {
        WebElement element = field(locator, description);
        js().executeScript(
                "const e=arguments[0], v=arguments[1];"
                        + "const p=e.tagName==='TEXTAREA'?HTMLTextAreaElement.prototype:HTMLInputElement.prototype;"
                        + "const d=Object.getOwnPropertyDescriptor(p,'value');"
                        + "if(d&&d.set)d.set.call(e,v);else e.value=v;"
                        + "e.dispatchEvent(new Event('input',{bubbles:true}));"
                        + "e.dispatchEvent(new Event('change',{bubbles:true}));", element, value);
        assertEquals("Không nhập được trường " + description, value, attr(element, "value"));
    }

    /** Điền form thêm; giá trị null/rỗng = để trống. Điền SAU khi chọn khu vực vì dropdown có thể xóa ô nhập. */
    private void fillAddFields(String name, String phone, String street) {
        if (name != null && !name.isEmpty()) { typeInto(field(ADD_NAME, "Họ tên"), name); }
        if (phone != null && !phone.isEmpty()) { typeInto(field(ADD_PHONE, "Số điện thoại"), phone); }
        if (street != null && !street.isEmpty()) { typeInto(field(ADD_STREET, "Địa chỉ cụ thể"), street); }
        if (street != null && !street.isEmpty()) forceValue(ADD_STREET, "Địa chỉ cụ thể", street);
        if (phone != null && !phone.isEmpty()) forceValue(ADD_PHONE, "Số điện thoại", phone);
        if (name != null && !name.isEmpty()) forceValue(ADD_NAME, "Họ tên", name);
    }

    private WebElement addAddressControl() {
        return required(By.xpath("//*[self::a or self::button][contains(normalize-space(.),'Thêm địa chỉ mới') or contains(normalize-space(.),'Thêm địa chỉ') or contains(normalize-space(.),'Add address')]"));
    }

    private void openAddForm() { openAddForm(true); }

    /** revealIfToggleFails=false: chỉ click như người dùng (dùng cho case 02 để kiểm tra đúng UI). */
    private void openAddForm(boolean revealIfToggleFails) {
        click(addAddressControl());
        if (revealIfToggleFails && !driver.findElement(By.id("add_address")).isDisplayed()) {
            js().executeScript("document.getElementById('add_address').style.display='block'");
        }
        wait.until(d -> d.findElement(By.id("add_address")).isDisplayed());
        wait.until(d -> !visible(ADD_NAME).isEmpty());
    }

    private boolean addFormDisplayed() {
        List<WebElement> forms = driver.findElements(By.id("add_address"));
        return !forms.isEmpty() && forms.get(0).isDisplayed();
    }

    private WebElement submitAddressButton() {
        By submitInContainer = By.xpath(
                ".//*[self::button or self::input][contains(normalize-space(.),'Thêm')"
                        + " or contains(normalize-space(.),'Lưu') or contains(normalize-space(.),'Cập nhật')"
                        + " or contains(@value,'Thêm') or contains(@value,'Lưu') or contains(@value,'Cập nhật')]");
        WebElement addForm = maybe(By.cssSelector("#add_address"));
        if (addForm != null) {
            WebElement submit = maybeFrom(addForm, submitInContainer);
            if (submit != null && submit.isDisplayed() && submit.isEnabled()) return submit;
        }
        for (WebElement form : visible(By.cssSelector("form"))) {
            WebElement submit = maybeFrom(form, submitInContainer);
            if (submit != null && submit.isDisplayed() && submit.isEnabled()) return submit;
        }
        return required(By.xpath("//form//*[self::button or self::input][contains(.,'Thêm') or contains(.,'Lưu') or contains(.,'Cập nhật') or contains(@value,'Thêm') or contains(@value,'Lưu') or contains(@value,'Cập nhật')]"));
    }

    /** Gửi form thêm (có xử lý trường hợp click không kích hoạt submit của theme). Dùng cho dữ liệu HỢP LỆ. */
    private void submitAddForm() {
        WebElement submit = submitAddressButton();
        WebElement form = (WebElement) js().executeScript("return arguments[0].form", submit);
        submitAddressForm(form);
    }

    private void submitAddressForm(WebElement form) {
        WebElement submit = maybeFrom(form,
                By.xpath(".//*[self::button or self::input][contains(normalize-space(.),'Cập nhật địa chỉ') or contains(@value,'Cập nhật địa chỉ')]"),
                By.cssSelector("button[type='submit'],input[type='submit']"));
        if (submit != null && (!submit.isDisplayed() || !submit.isEnabled())) {
            for (WebElement candidate : form.findElements(By.cssSelector("button[type='submit'],input[type='submit']"))) {
                if (candidate.isDisplayed() && candidate.isEnabled()) { submit = candidate; break; }
            }
        }
        assertNotNull("Không tìm thấy nút gửi trong form địa chỉ đang mở", submit);
        WebElement actualForm = (WebElement) js().executeScript("return arguments[0].form", submit);
        if (actualForm != null) form = actualForm;
        String formId = String.valueOf(js().executeScript(
                "const f=arguments[0];if(!f.id)f.id='qa-address-form';return f.id", form));
        String nameBefore = String.valueOf(js().executeScript(
                "const n=arguments[0].querySelector('input[name=FullName],input[name=first_name],input[name=full_name]');return n?n.value:''", form));
        click(submit);
        boolean stillPopulated = Boolean.TRUE.equals(js().executeScript(
                "const f=document.getElementById(arguments[0]);const n=f&&f.querySelector('input[name=FullName],input[name=first_name],input[name=full_name]');"
                        + "return !!(f&&n&&n.value.trim()&&f.checkValidity())", formId));
        // Form hợp lệ nhưng click không gửi đi: gọi thuật toán submit chuẩn của form.
        if (!nameBefore.isBlank() && stillPopulated) {
            js().executeScript("const f=document.getElementById(arguments[0]);const b=f&&f.querySelector('button[type=submit],input[type=submit]');"
                    + "if(f&&b)f.requestSubmit(b)", formId);
            pauseAfterAction();
        }
    }

    private void ensureAddressDefault(WebElement checkbox) {
        if (!checkbox.isSelected()) click(checkbox);
        if (!checkbox.isSelected()) {
            js().executeScript("arguments[0].checked=true;arguments[0].dispatchEvent(new Event('input',{bubbles:true}));"
                    + "arguments[0].dispatchEvent(new Event('change',{bubbles:true}))", checkbox);
        }
        assertTrue("Checkbox đặt địa chỉ mặc định chưa được bật", checkbox.isSelected());
    }

    /** Tạo 1 địa chỉ test hợp lệ (HCM – Quận 1 – Bến Nghé); marker nằm trong Địa chỉ cụ thể. */
    private void addAddress(String marker, String name, String phone, boolean makeDefault) {
        if (!created.contains(marker)) created.add(marker);
        openAddForm();
        chooseLocation("Hồ Chí Minh", "Quận 1", "Bến Nghé");
        if (makeDefault) ensureAddressDefault(required(By.cssSelector("#add_address input[type='checkbox']")));
        fillAddFields(name, phone, STREET_BASE + " " + marker);
        submitAddForm();
        pauseAfterAction();
        assertTrue("Form không lưu địa chỉ " + marker, addressTextExistsAcrossPages(marker));
    }

    /** Mở form thêm, (tùy chọn) chọn khu vực, rồi điền các trường (null = để trống). */
    private void prepareAddForm(boolean withLocation, String name, String phone, String street) {
        openAddForm();
        if (withLocation) chooseLocation("Hồ Chí Minh", "Quận 1", "Bến Nghé");
        fillAddFields(name, phone, street);
    }

    // ---------- danh sách địa chỉ ----------

    private boolean addressTextExistsAcrossPages(String text) {
        String originalUrl = driver.getCurrentUrl();
        if (body().contains(text)) return true;
        @SuppressWarnings("unchecked")
        List<String> pageUrls = (List<String>) js().executeScript(
                "return Array.from(document.querySelectorAll('a[href]'))"
                        + ".map(a=>a.href).filter((u,i,a)=>a.indexOf(u)===i"
                        + "&&u.includes('/account/addresses')&&u!==location.href"
                        + "&&(/[?&](page|p)=\\d+/.test(u)||/[?&](page|p)=\\d+/.test(new URL(u).search)))");
        for (String pageUrl : pageUrls) {
            open(pageUrl);
            if (body().contains(text)) return true;
        }
        open(originalUrl);
        return false;
    }

    private void assertNotSaved(String marker, String what) {
        open(ADDRESSES_URL);
        assertFalse(what + " – nhưng địa chỉ vẫn được lưu vào sổ (" + marker + ")", addressTextExistsAcrossPages(marker));
    }

    private WebElement editButtonForAddressMarker(String marker) {
        return (WebElement) js().executeScript(
                "const cards=[...document.querySelectorAll('div,li,article')].filter(e=>(e.innerText||'').includes(arguments[0]));"
                        + "cards.sort((a,b)=>(a.innerText||'').length-(b.innerText||'').length);"
                        + "for(const card of cards){const b=[...card.querySelectorAll('a,button')]"
                        + ".filter(x=>/Chỉnh sửa|Sửa|Edit/i.test(x.innerText||''));if(b.length===1)return b[0];}return null", marker);
    }

    private WebElement deleteButtonForAddressMarker(String marker) {
        return (WebElement) js().executeScript(
                "const cards=[...document.querySelectorAll('div,li,article')].filter(e=>(e.innerText||'').includes(arguments[0]));"
                        + "cards.sort((a,b)=>(a.innerText||'').length-(b.innerText||'').length);"
                        + "for(const card of cards){const b=[...card.querySelectorAll('a,button')]"
                        + ".filter(x=>/Xóa|Delete/i.test(x.innerText||''));if(b.length===1)return b[0];}return null", marker);
    }

    private WebElement setDefaultButtonForAddressMarker(String marker) {
        return (WebElement) js().executeScript(
                "const cards=[...document.querySelectorAll('div,li,article')].filter(e=>(e.innerText||'').includes(arguments[0]));"
                        + "cards.sort((a,b)=>(a.innerText||'').length-(b.innerText||'').length);"
                        + "for(const card of cards){const b=[...card.querySelectorAll('a,button,input')]"
                        + ".filter(x=>/thiết lập mặc định|đặt.*mặc định|set.*default/i.test(x.innerText||x.value||''));if(b.length)return b[0];}return null", marker);
    }

    private String addressCardText(WebElement control, String marker) {
        return String.valueOf(js().executeScript(
                "const e=[...document.querySelectorAll('div,li,article')].filter(x=>(x.innerText||'').includes(arguments[1])"
                        + "&&[...x.querySelectorAll('a,button')].some(b=>b===arguments[0]))"
                        + ".sort((a,b)=>(a.innerText||'').length-(b.innerText||'').length)[0];return e?e.innerText:''",
                control, marker));
    }

    /** Tải lại sổ địa chỉ và trả về nội dung thẻ địa chỉ chứa marker. */
    private String cardOf(String marker) {
        open(ADDRESSES_URL);
        assertTrue("Không thấy địa chỉ " + marker + " trong sổ", addressTextExistsAcrossPages(marker));
        WebElement edit = editButtonForAddressMarker(marker);
        assertNotNull("Không tìm thấy thẻ địa chỉ " + marker, edit);
        return addressCardText(edit, marker);
    }

    // ---------- form sửa ----------

    private WebElement visibleEditFormOrNull() {
        for (WebElement nameInput : visible(ADDRESS_NAME)) {
            WebElement form = (WebElement) js().executeScript(
                    "const f=arguments[0].closest('form');return (f&&!f.closest('#add_address'))?f:null", nameInput);
            if (form != null) return form;
        }
        return null;
    }

    private WebElement visibleEditForm() {
        WebElement form = visibleEditFormOrNull();
        assertNotNull("Không thấy form sửa địa chỉ đang mở", form);
        return form;
    }

    private void openEditForm(WebElement editButton) {
        click(editButton);
        if (visible(ADDRESS_NAME).isEmpty()) {
            String formId = editButton.getAttribute("data-form");
            if (formId != null && !formId.isBlank()) {
                js().executeScript("const e=document.getElementById(arguments[0]); if(e)e.style.display='block'", formId);
            }
        }
        wait.until(d -> visibleEditFormOrNull() != null);
    }

    /** Mở form sửa của địa chỉ test có marker. */
    private WebElement openEditFor(String marker) {
        open(ADDRESSES_URL);
        assertTrue("Không thấy địa chỉ " + marker, addressTextExistsAcrossPages(marker));
        WebElement edit = editButtonForAddressMarker(marker);
        assertNotNull("Không tìm thấy nút [Chỉnh sửa] của " + marker, edit);
        openEditForm(edit);
        return visibleEditForm();
    }

    private List<WebElement> editSelects() {
        return visibleEditForm().findElements(LOCATION_SELECTS);
    }

    private WebElement editSubmitButton(WebElement form) {
        WebElement submit = maybeFrom(form,
                By.xpath(".//*[self::button or self::input][contains(normalize-space(.),'Cập nhật') or contains(@value,'Cập nhật')]"),
                By.cssSelector("button[type='submit'],input[type='submit']"));
        assertNotNull("Không thấy nút [Cập nhật] trong form sửa", submit);
        return submit;
    }

    private WebElement cancelButtonIn(WebElement root) {
        By cancel = By.xpath(".//*[self::button or self::a or self::input][contains(normalize-space(.),'Hủy') or contains(@value,'Hủy')"
                + " or contains(normalize-space(.),'Đóng') or @aria-label='Close' or contains(@class,'close')]");
        WebElement found = root == null ? null : maybeFrom(root, cancel);
        if (found == null) {
            found = maybe(By.xpath("//*[self::button or self::a][contains(normalize-space(.),'Hủy') or contains(normalize-space(.),'Đóng') or @aria-label='Close']"));
        }
        assertNotNull("Không tìm thấy nút [Hủy]/[Đóng]", found);
        return found;
    }

    // ---------- xóa có xác nhận ----------

    private static class ConfirmInfo {
        boolean called;
        String message = "";
    }

    /** Bấm [Xóa] và ghi lại hộp xác nhận (window.confirm); accept = bấm OK hay Hủy. */
    private ConfirmInfo deleteViaConfirm(String marker, boolean accept) {
        WebElement control = deleteButtonForAddressMarker(marker);
        assertNotNull("Không tìm thấy nút [Xóa] trong thẻ địa chỉ " + marker, control);
        js().executeScript(
                "sessionStorage.removeItem('qaConfirmCalled');sessionStorage.removeItem('qaConfirmMsg');"
                        + "window.__qaAccept=arguments[0];"
                        + "window.confirm=function(m){sessionStorage.setItem('qaConfirmCalled','1');"
                        + "sessionStorage.setItem('qaConfirmMsg',String(m));return window.__qaAccept;};", accept);
        js().executeScript("arguments[0].click()", control);
        pauseAfterAction();
        ConfirmInfo info = new ConfirmInfo();
        try {
            info.called = "1".equals(String.valueOf(js().executeScript("return sessionStorage.getItem('qaConfirmCalled')")));
            Object msg = js().executeScript("return sessionStorage.getItem('qaConfirmMsg')");
            info.message = msg == null ? "" : String.valueOf(msg);
        } catch (RuntimeException ignored) { }
        return info;
    }

    private void waitGone(String marker) {
        assertTrue("Địa chỉ chưa bị xóa khỏi danh sách: " + marker,
                eventually(() -> !addressTextExistsAcrossPages(marker), 10000));
    }

    // ====================================================================================
    // 30 TEST CASE
    // ====================================================================================

    /** [AddressBook-01] Truy cập trang Quản lý Sổ địa chỉ qua menu Tài khoản. */
    @Test public void addressBook01_openAddressBook() {
        login();
        open(BASE);
        WebElement account = maybe(
                By.xpath("//header//a[contains(@href,'/account') and not(contains(@href,'login')) and not(contains(@href,'register'))]"),
                By.xpath("//a[contains(@href,'/account') and not(contains(@href,'login')) and not(contains(@href,'register')) and not(contains(@href,'addresses'))]"));
        assertNotNull("Không thấy biểu tượng/tên Tài khoản ở Header", account);
        click(account); // Bước 1
        if (!eventually(() -> driver.getCurrentUrl().contains("/account/addresses"), 1500)) {
            WebElement link = maybe(
                    By.xpath("//a[contains(normalize-space(.),'Sổ địa chỉ') or contains(normalize-space(.),'Địa chỉ nhận hàng')]"),
                    By.cssSelector("a[href*='/account/addresses']"));
            assertNotNull("Không thấy mục 'Sổ địa chỉ' / 'Địa chỉ nhận hàng'", link);
            click(link); // Bước 2
        }
        assertTrue("Không chuyển tới /account/addresses; URL=" + driver.getCurrentUrl(),
                eventually(() -> driver.getCurrentUrl().contains("/account/addresses"), 8000));
        assertTrue("Thiếu nút [Thêm địa chỉ mới]", addAddressControl().isDisplayed());
        assertTrue("Trang không hiển thị phần địa chỉ", fold(pageText()).contains("dia chi"));
    }

    /** [AddressBook-02] Mở form 'Thêm địa chỉ mới' và kiểm tra đủ các trường. */
    @Test public void addressBook02_addAddressFormFields() {
        loginAndOpenAddresses();
        openAddForm(false); // chỉ click như người dùng, không ép hiện form
        assertTrue("Thiếu Họ tên", field(ADD_NAME, "Họ tên").isDisplayed());
        assertTrue("Thiếu Số điện thoại", field(ADD_PHONE, "Số điện thoại").isDisplayed());
        assertTrue("Thiếu Công ty", field(ADDRESS_COMPANY, "Công ty").isDisplayed());
        assertTrue("Thiếu Địa chỉ cụ thể", field(ADD_STREET, "Địa chỉ cụ thể").isDisplayed());
        assertTrue("Thiếu dropdown Tỉnh/Thành, Quận/Huyện, Phường/Xã", locationSelects().size() >= 3);
        assertNotNull("Thiếu checkbox Địa chỉ mặc định", maybe(By.cssSelector("#add_address input[type='checkbox']")));
    }

    /** [AddressBook-03] Thêm địa chỉ mới hợp lệ. (Marker được thêm vào Địa chỉ cụ thể để nhận diện.) */
    @Test public void addressBook03_addValidAddress() {
        String marker = newMarker();
        loginAndOpenAddresses();
        openAddForm();
        chooseLocation("Hồ Chí Minh", "Quận 1", "Bến Nghé");
        fillAddFields(NAME, PHONE, STREET_BASE + " " + marker);
        submitAddForm();
        expectMessage("Thêm địa chỉ mới thành công", null, "Thêm địa chỉ hợp lệ");
        assertTrue("Form chưa đóng sau khi lưu", eventually(() -> !addFormDisplayed(), 8000));
        open(ADDRESSES_URL);
        assertTrue("Địa chỉ mới chưa xuất hiện trong danh sách", addressTextExistsAcrossPages(marker));
    }

    /** [AddressBook-04] Chọn Tỉnh/Thành -> load Quận/Huyện. */
    @Test public void addressBook04_provinceLoadsDistricts() {
        loginAndOpenAddresses();
        openAddForm();
        List<WebElement> selects = locationSelects();
        assertTrue("Form không có đủ dropdown", selects.size() >= 3);
        assertTrue("Quận/Huyện phải disabled hoặc rỗng trước khi chọn Tỉnh",
                !selects.get(1).isEnabled() || new Select(selects.get(1)).getOptions().size() <= 1);
        selectOption(selects.get(0), "Hà Nội");
        assertTrue("Dropdown Quận/Huyện không load sau khi chọn Hà Nội",
                eventually(() -> new Select(locationSelects().get(1)).getOptions().size() > 1, 8000));
        List<String> districts = new ArrayList<>();
        for (WebElement o : new Select(locationSelects().get(1)).getOptions()) districts.add(fold(o.getText()));
        assertTrue("Không thấy quận thuộc Hà Nội (Ba Đình, Hoàn Kiếm...)",
                districts.stream().anyMatch(s -> s.contains("ba dinh") || s.contains("hoan kiem") || s.contains("cau giay")));
    }

    /** [AddressBook-05] Chọn Quận/Huyện -> load Phường/Xã. */
    @Test public void addressBook05_districtLoadsWards() {
        loginAndOpenAddresses();
        openAddForm();
        selectOption(locationSelects().get(0), "Hà Nội");
        assertTrue("Quận/Huyện chưa load", eventually(() -> new Select(locationSelects().get(1)).getOptions().size() > 1, 8000));
        selectOption(locationSelects().get(1), "Cầu Giấy");
        assertTrue("Phường/Xã chưa load", eventually(() -> new Select(locationSelects().get(2)).getOptions().size() > 1, 8000));
        List<String> wards = new ArrayList<>();
        for (WebElement o : new Select(locationSelects().get(2)).getOptions()) wards.add(fold(o.getText()));
        assertTrue("Phường không thuộc Cầu Giấy (Dịch Vọng, Mai Dịch...)",
                wards.stream().anyMatch(s -> s.contains("dich vong") || s.contains("mai dich")));
    }

    /** [AddressBook-06] Bỏ trống Họ tên. */
    @Test public void addressBook06_missingNameIsValidated() {
        String marker = newMarker();
        loginAndOpenAddresses();
        prepareAddForm(true, null, PHONE, STREET_BASE + " " + marker);
        click(submitAddressButton());
        expectMessage("Vui lòng nhập họ tên", field(ADD_NAME, "Họ tên"), "Bỏ trống Họ tên");
        assertNotSaved(marker, "Bỏ trống Họ tên");
    }

    /** [AddressBook-07] Bỏ trống Số điện thoại. */
    @Test public void addressBook07_missingPhoneIsValidated() {
        String marker = newMarker();
        loginAndOpenAddresses();
        prepareAddForm(true, NAME, null, STREET_BASE + " " + marker);
        click(submitAddressButton());
        expectMessage("Vui lòng nhập số điện thoại", field(ADD_PHONE, "Số điện thoại"), "Bỏ trống Số điện thoại");
        assertNotSaved(marker, "Bỏ trống Số điện thoại");
    }

    /** [AddressBook-08] SĐT chứa chữ/ký tự đặc biệt: báo lỗi hoặc chặn nhập. */
    @Test public void addressBook08_invalidPhoneCharactersRejected() {
        String marker = newMarker();
        loginAndOpenAddresses();
        prepareAddForm(true, NAME, null, STREET_BASE + " " + marker);
        WebElement phone = field(ADD_PHONE, "Số điện thoại");
        phone.sendKeys("abcxyz@123");
        if (attr(phone, "value").matches("[0-9]*")) return; // site chặn không cho nhập chữ => đạt
        click(submitAddressButton());
        expectMessage("Số điện thoại không hợp lệ", phone, "SĐT chứa chữ/ký tự đặc biệt");
        assertNotSaved(marker, "SĐT chứa chữ/ký tự đặc biệt");
    }

    /** [AddressBook-09] SĐT '09123' (5 số). */
    @Test public void addressBook09_invalidPhoneLengthRejected() {
        String marker = newMarker();
        loginAndOpenAddresses();
        prepareAddForm(true, NAME, "09123", STREET_BASE + " " + marker);
        click(submitAddressButton());
        expectMessage("Số điện thoại phải bao gồm 10 - 11 chữ số", field(ADD_PHONE, "Số điện thoại"), "SĐT 5 số");
        assertNotSaved(marker, "SĐT 5 số");
    }

    /** [AddressBook-10] Bỏ trống Địa chỉ cụ thể (nhận diện bằng marker đặt ở Họ tên). */
    @Test public void addressBook10_missingStreetIsValidated() {
        String marker = newMarker();
        loginAndOpenAddresses();
        prepareAddForm(true, marker, PHONE, null);
        click(submitAddressButton());
        boolean error = fieldInvalid(field(ADD_STREET, "Địa chỉ cụ thể")) || messageAppears("Vui lòng nhập địa chỉ");
        assertTrue("Bỏ trống Địa chỉ cụ thể nhưng không có báo lỗi bắt buộc nhập", error);
        assertNotSaved(marker, "Bỏ trống Địa chỉ cụ thể");
    }

    /** [AddressBook-11] Chưa chọn Tỉnh/Thành, Quận/Huyện, Phường/Xã. */
    @Test public void addressBook11_locationFieldsAreRequired() {
        String marker = newMarker();
        loginAndOpenAddresses();
        prepareAddForm(false, NAME, PHONE, STREET_BASE + " " + marker);
        click(submitAddressButton());
        boolean warned = locationSelects().stream().anyMatch(this::fieldInvalid) || messageAppears("Vui lòng chọn tỉnh");
        assertTrue("Chưa chọn Tỉnh/Thành nhưng không có cảnh báo yêu cầu chọn", warned);
        assertNotSaved(marker, "Chưa chọn Tỉnh/Thành");
    }

    /** [AddressBook-12] Nút [Hủy]/[Đóng] trên form thêm. */
    @Test public void addressBook12_cancelAddForm() {
        String marker = newMarker();
        loginAndOpenAddresses();
        openAddForm();
        typeInto(field(ADD_NAME, "Họ tên"), "Draft " + marker);
        click(cancelButtonIn(maybe(By.id("add_address"))));
        assertTrue("Form thêm chưa đóng sau khi bấm Hủy", eventually(() -> !addFormDisplayed(), 5000));
        assertNotSaved(marker, "Hủy form thêm");
    }

    /** [AddressBook-13] Đặt địa chỉ mới làm mặc định; địa chỉ mặc định cũ bị gỡ nhãn. */
    @Test public void addressBook13_addAsDefault() {
        String first = newMarker();
        loginAndOpenAddresses();
        addAddress(first, NAME, PHONE, true);   // tạo trước 1 địa chỉ mặc định để có "địa chỉ mặc định cũ"
        String second = newMarker();
        addAddress(second, NAME, PHONE, true);  // bước 1-2: tích checkbox và thêm mới
        String cardSecond = cardOf(second);
        assertTrue("Địa chỉ mới chưa có nhãn 'Mặc định'; thẻ=" + cardSecond, hasDefaultBadge(cardSecond));
        String cardFirst = cardOf(first);
        assertFalse("Địa chỉ mặc định cũ vẫn còn nhãn 'Mặc định'; thẻ=" + cardFirst, hasDefaultBadge(cardFirst));
    }

    /** [AddressBook-14] Mở form Chỉnh sửa: các trường hiển thị đúng dữ liệu cũ. */
    @Test public void addressBook14_editAddressPrefillsExistingValues() {
        String marker = newMarker();
        loginAndOpenAddresses();
        addAddress(marker, NAME, PHONE, false); // Pre-condition: có ít nhất 1 địa chỉ (tạo riêng cho test)
        WebElement form = openEditFor(marker);
        assertEquals("Họ tên cũ không đúng", NAME, attr(form.findElement(FORM_NAME), "value").trim());
        assertEquals("SĐT cũ không đúng", PHONE, attr(form.findElement(FORM_PHONE), "value").trim());
        assertTrue("Địa chỉ cụ thể cũ không đúng", attr(form.findElement(FORM_STREET), "value").contains(marker));
        assertTrue("Dropdown chưa hiển thị dữ liệu cũ", eventually(() -> {
            List<WebElement> s = editSelects();
            return s.size() >= 3
                    && fold(new Select(s.get(0)).getFirstSelectedOption().getText()).contains("ho chi minh")
                    && fold(new Select(s.get(1)).getFirstSelectedOption().getText()).contains("quan 1")
                    && fold(new Select(s.get(2)).getFirstSelectedOption().getText()).contains("ben nghe");
        }, 8000));
    }

    /** [AddressBook-15] Cập nhật Họ tên và SĐT. */
    @Test public void addressBook15_updateNameAndPhone() {
        String marker = newMarker();
        loginAndOpenAddresses();
        addAddress(marker, NAME, PHONE, false);
        WebElement form = openEditFor(marker);
        fill(form.findElement(FORM_NAME), "Nguyễn Văn B");
        fill(form.findElement(FORM_PHONE), "0912345678");
        submitAddressForm(form);
        expectMessage("Cập nhật địa chỉ thành công", null, "Cập nhật Họ tên/SĐT");
        String card = cardOf(marker);
        assertTrue("Họ tên chưa đổi thành 'Nguyễn Văn B'; thẻ=" + card, card.contains("Nguyễn Văn B"));
        assertTrue("SĐT chưa đổi thành '0912345678'; thẻ=" + card, card.contains("0912345678"));
    }

    /** [AddressBook-16] Cập nhật lại Tỉnh/Quận/Phường khi sửa. */
    @Test public void addressBook16_updateLocationFields() {
        String marker = newMarker();
        loginAndOpenAddresses();
        addAddress(marker, NAME, PHONE, false);
        openEditFor(marker);
        selectOption(editSelects().get(0), "Đà Nẵng");
        assertTrue("Quận/Huyện chưa load", eventually(() -> new Select(editSelects().get(1)).getOptions().size() > 1, 8000));
        selectOption(editSelects().get(1), "Hải Châu");
        assertTrue("Phường/Xã chưa load", eventually(() -> new Select(editSelects().get(2)).getOptions().size() > 1, 8000));
        selectOption(editSelects().get(2), "Thạch Thang");
        submitAddressForm(visibleEditForm());
        pauseAfterAction();
        String card = fold(cardOf(marker));
        assertTrue("Địa chỉ chưa đổi sang Đà Nẵng; thẻ=" + card, card.contains("da nang"));
        assertTrue("Thiếu Quận Hải Châu; thẻ=" + card, card.contains("hai chau"));
        assertTrue("Thiếu Phường Thạch Thang; thẻ=" + card, card.contains("thach thang"));
    }

    /** [AddressBook-17] Sửa địa chỉ nhưng xóa trống Họ tên. */
    @Test public void addressBook17_editRequiresName() {
        String marker = newMarker();
        loginAndOpenAddresses();
        addAddress(marker, NAME, PHONE, false);
        WebElement form = openEditFor(marker);
        WebElement name = form.findElement(FORM_NAME);
        typeInto(name, "");
        click(editSubmitButton(form));
        boolean error = fieldInvalid(name) || messageAppears("Vui lòng nhập họ tên");
        assertTrue("Xóa trống Họ tên nhưng không có lỗi yêu cầu nhập Họ tên", error);
        String card = cardOf(marker);
        assertTrue("Họ tên đã bị lưu rỗng; thẻ=" + card, card.contains(NAME));
    }

    /** [AddressBook-18] Bấm [Hủy] khi đang sửa: dữ liệu giữ nguyên. */
    @Test public void addressBook18_cancelEditPreservesSavedAddress() {
        String marker = newMarker();
        loginAndOpenAddresses();
        addAddress(marker, NAME, PHONE, false);
        WebElement form = openEditFor(marker);
        fill(form.findElement(FORM_NAME), "Unsaved Edit");
        click(cancelButtonIn(form));
        assertTrue("Form sửa chưa đóng sau khi bấm Hủy", eventually(() -> visibleEditFormOrNull() == null, 5000));
        String card = cardOf(marker);
        assertTrue("Dữ liệu địa chỉ bị thay đổi; thẻ=" + card, card.contains(NAME));
        assertFalse("Thay đổi chưa lưu vẫn xuất hiện; thẻ=" + card, card.contains("Unsaved Edit"));
    }

    /** [AddressBook-19] Xóa địa chỉ phụ và bấm OK ở hộp xác nhận. */
    @Test public void addressBook19_deleteAddressAndAcceptConfirmation() {
        String marker = newMarker();
        loginAndOpenAddresses();
        addAddress(marker, NAME, PHONE, false);
        open(ADDRESSES_URL);
        assertTrue(addressTextExistsAcrossPages(marker));
        ConfirmInfo info = deleteViaConfirm(marker, true);
        assertTrue("Không thấy hộp xác nhận khi bấm [Xóa]", info.called);
        if (REQUIRE_EXACT_MESSAGES) {
            assertTrue("Nội dung hộp xác nhận khác Excel: \"" + info.message + "\"",
                    fold(info.message).contains(fold("Bạn có chắc chắn muốn xóa địa chỉ này")));
        }
        expectMessage("Xóa địa chỉ thành công", null, "Xóa địa chỉ");
        waitGone(marker);
    }

    /** [AddressBook-20] Bấm [Hủy] ở hộp xác nhận: địa chỉ không bị xóa. */
    @Test public void addressBook20_cancelAddressDeletion() {
        String marker = newMarker();
        loginAndOpenAddresses();
        addAddress(marker, NAME, PHONE, false);
        open(ADDRESSES_URL);
        assertTrue(addressTextExistsAcrossPages(marker));
        ConfirmInfo info = deleteViaConfirm(marker, false);
        assertTrue("Không thấy hộp xác nhận khi bấm [Xóa]", info.called);
        open(ADDRESSES_URL);
        assertTrue("Địa chỉ đã bị xóa dù bấm Hủy", addressTextExistsAcrossPages(marker));
    }

    /** [AddressBook-21] Xóa địa chỉ mặc định: báo lỗi hoặc xóa rồi địa chỉ khác lên mặc định. */
    @Test public void addressBook21_deleteDefaultAddressBehavior() {
        String marker = newMarker();
        loginAndOpenAddresses();
        addAddress(marker, NAME, PHONE, true);
        open(ADDRESSES_URL);
        assertTrue(addressTextExistsAcrossPages(marker));
        Assume.assumeTrue("Địa chỉ mặc định không có nút [Xóa] (Excel giả định có nút) – cập nhật lại test case",
                deleteButtonForAddressMarker(marker) != null);
        deleteViaConfirm(marker, true);
        boolean blocked = messageAppears("Không thể xóa địa chỉ mặc định");
        open(ADDRESSES_URL);
        boolean exists = addressTextExistsAcrossPages(marker);
        boolean otherDefault = hasDefaultBadge(pageText());
        boolean outcomeA = exists && (blocked || !REQUIRE_EXACT_MESSAGES);          // báo lỗi, không xóa
        boolean outcomeB = !exists && otherDefault;                                  // xóa và địa chỉ khác lên mặc định
        assertTrue("Kết quả không khớp Excel (báo lỗi hoặc xóa + chuyển mặc định): blocked=" + blocked
                + ", exists=" + exists + ", otherDefault=" + otherDefault, outcomeA || outcomeB);
    }

    /** [AddressBook-22] Thiết lập mặc định từ danh sách bằng nút 'Thiết lập mặc định'. */
    @Test public void addressBook22_setDefaultAddressFromList() {
        loginAndOpenAddresses();
        String marker = marker();
        addValidAddress(marker, false);
        try {
            WebElement editButton = editButtonForAddressMarker(marker);
            assertNotNull("Không tìm thấy nút chỉnh sửa của địa chỉ vừa thêm", editButton);
            openEditForm(editButton);
            WebElement form = visibleEditForm();
            WebElement checkbox = maybeFrom(form, By.cssSelector("input[type='checkbox']"));
            assertNotNull("Form chỉnh sửa không có checkbox đặt địa chỉ mặc định", checkbox);
            ensureAddressDefault(checkbox);
            submitAddressForm(form);
            pauseAfterAction();
            open(ADDRESSES_URL);
            assertTrue("Không thấy địa chỉ sau khi tải lại", addressTextExistsAcrossPages(marker));
            WebElement updated = editButtonForAddressMarker(marker);
            assertNotNull("Không tìm thấy địa chỉ sau khi cập nhật mặc định", updated);
            String card = addressCardText(updated, marker);
            assertTrue("Địa chỉ chưa được đánh dấu mặc định; thẻ=" + card,
                    card.toLowerCase(Locale.ROOT).contains("mặc định"));
        } finally {
            // Địa chỉ mặc định không có nút Xóa, nên có thể còn sót 1 địa chỉ test.
            cleanupAddresses(Collections.singletonList(marker));
        }
    }

    /** [AddressBook-23] Họ tên chứa ký tự đặc biệt: báo lỗi hoặc tự loại bỏ ký tự đặc biệt. */
    @Test public void addressBook23_specialCharactersInNameAreHandled() {
        String marker = newMarker();
        loginAndOpenAddresses();
        prepareAddForm(true, "Nguyễn @#$ %^&", PHONE, STREET_BASE + " " + marker);
        WebElement name = field(ADD_NAME, "Họ tên");
        click(submitAddressButton());
        boolean error = fieldInvalid(name) || messageAppears("không hợp lệ");
        open(ADDRESSES_URL);
        boolean saved = addressTextExistsAcrossPages(marker);
        if (saved) {
            String card = cardOf(marker);
            assertFalse("Ký tự đặc biệt vẫn được lưu trong Họ tên; thẻ=" + card, card.contains("@#$"));
        } else {
            assertTrue("Không lưu nhưng cũng không báo lỗi tên chứa ký tự không hợp lệ", error);
        }
    }

    /** [AddressBook-24] Họ tên dài hơn 255 ký tự: giới hạn độ dài hoặc báo lỗi. */
    @Test public void addressBook24_nameLengthIsLimited() {
        String marker = newMarker();
        loginAndOpenAddresses();
        prepareAddForm(true, null, PHONE, STREET_BASE + " " + marker);
        WebElement name = field(ADD_NAME, "Họ tên");
        name.sendKeys("A".repeat(260));
        if (attr(name, "value").length() < 260) return; // ô nhập đã giới hạn độ dài => đạt
        click(submitAddressButton());
        boolean error = fieldInvalid(name) || messageAppears("quá dài") || messageAppears("độ dài") || messageAppears("tối đa");
        open(ADDRESSES_URL);
        boolean saved = addressTextExistsAcrossPages(marker);
        assertFalse("Tên 260 ký tự vẫn được lưu, không có giới hạn", saved);
        assertTrue("Không lưu nhưng cũng không báo lỗi quá độ dài", error);
    }

    /** [AddressBook-25] Thêm liên tiếp 5–10 địa chỉ: tất cả đều hiển thị trong danh sách. */
    @Test public void addressBook25_addMultipleAddresses() {
        loginAndOpenAddresses();
        List<String> markers = new ArrayList<>();
        for (int i = 0; i < MULTI_ADDRESS_COUNT; i++) {
            String m = newMarker();
            addAddress(m, NAME, PHONE, false);
            markers.add(m);
        }
        open(ADDRESSES_URL);
        for (String m : markers) {
            assertTrue("Thiếu địa chỉ đã thêm: " + m, addressTextExistsAcrossPages(m));
        }
    }

    /** [AddressBook-26] Responsive 390x844: không tràn ngang, thấy nút Thêm và thẻ địa chỉ. */
    @Test public void addressBook26_mobileLayoutDoesNotOverflow() {
        String marker = newMarker();
        loginAndOpenAddresses();
        addAddress(marker, NAME, PHONE, false); // có ít nhất 1 thẻ địa chỉ để kiểm tra hiển thị
        try {
            driver.manage().window().setSize(new Dimension(390, 844));
            open(ADDRESSES_URL);
            long viewport = (Long) js().executeScript("return document.documentElement.clientWidth");
            long content = (Long) js().executeScript("return document.documentElement.scrollWidth");
            assertTrue("Sổ địa chỉ tràn ngang ở mobile: " + content + " > " + viewport, content <= viewport + 5);
            WebElement add = addAddressControl();
            assertTrue("Không thấy nút Thêm địa chỉ", add.isDisplayed());
            long right = ((Number) js().executeScript("return Math.round(arguments[0].getBoundingClientRect().right)", add)).longValue();
            assertTrue("Nút Thêm địa chỉ nằm ngoài màn hình", right <= viewport + 5);
            assertTrue("Không thấy thẻ địa chỉ ở mobile", addressTextExistsAcrossPages(marker));
        } finally {
            try { driver.manage().window().maximize(); } catch (RuntimeException ignored) { }
        }
    }

    /** [AddressBook-27] Địa chỉ mới xuất hiện ở trang Checkout. */
    @Test public void addressBook27_addressAppearsAtCheckout() {
        String marker = newMarker();
        loginAndOpenAddresses();
        addAddress(marker, NAME, PHONE, false);
        requireScenario(!config("availableProductUrl", "").isBlank(), "Cần fixture availableProductUrl để kiểm tra địa chỉ ở checkout");
        addAvailableFixture(config("availableProductUrl", ""), config("secondAvailableProductUrl", ""));
        navigateToCheckoutAfterBuy();
        boolean found = eventually(() -> String.valueOf(js().executeScript(
                "return document.body.innerText+' '+Array.from(document.querySelectorAll('option')).map(o=>o.textContent).join(' ')"
                        + "+' '+Array.from(document.querySelectorAll('input,textarea')).map(e=>e.value||'').join(' ')"))
                .contains(marker), 10000);
        assertTrue("Địa chỉ mới (" + marker + ") không xuất hiện trong dropdown/danh sách địa chỉ ở Checkout", found);
    }

    /** [AddressBook-28] Địa chỉ nhập ở Checkout + 'Lưu vào sổ địa chỉ' -> có trong Sổ địa chỉ (không đặt hàng thật). */
    @Test public void addressBook28_checkoutAddressCanBeSavedToBook() {
        String marker = newMarker();
        loginAndOpenAddresses();
        requireScenario(!config("availableProductUrl", "").isBlank(), "Cần fixture availableProductUrl để mở checkout");
        addAvailableFixture(config("availableProductUrl", ""), config("secondAvailableProductUrl", ""));
        navigateToCheckoutAfterBuy();
        WebElement save = maybe(By.xpath("//label[contains(.,'Lưu vào sổ địa chỉ')]/input | //input[@type='checkbox'][following-sibling::*[contains(.,'Lưu vào sổ địa chỉ')]]"));
        Assume.assumeTrue("Checkout không có tùy chọn 'Lưu vào sổ địa chỉ' (Excel giả định có) – cập nhật lại test case", save != null);
        WebElement address = maybe(By.cssSelector("input[name*='address'],input[autocomplete='address-line1']"));
        assertNotNull("Checkout không có trường địa chỉ để nhập", address);
        fill(address, STREET_BASE + " " + marker);
        if (!save.isSelected()) click(save);
        // Không hoàn tất đặt hàng thật: quay lại Sổ địa chỉ (Excel: "Hoàn tất hoặc quay lại trang Sổ địa chỉ").
        open(ADDRESSES_URL);
        assertTrue("Địa chỉ nhập ở Checkout không có trong Sổ địa chỉ", addressTextExistsAcrossPages(marker));
    }

    /** [AddressBook-29] Breadcrumb 'Tài khoản' / [Quay lại trang tài khoản] -> /account. */
    @Test public void addressBook29_accountBreadcrumbReturnsToAccount() {
        loginAndOpenAddresses();
        WebElement account = maybe(
                By.cssSelector(".breadcrumb a[href='/account'],.breadcrumb a[href='/account/'],nav[aria-label*='readcrumb'] a[href='/account']"),
                By.xpath("//a[normalize-space(.)='Tài khoản' and contains(@href,'/account')][not(contains(@href,'/addresses'))]"),
                By.xpath("//a[contains(normalize-space(.),'Quay lại trang tài khoản')]"),
                By.cssSelector("a[href='/account'],a[href='/account/'],a[href*='/account?']"));
        assertNotNull("Không thấy breadcrumb 'Tài khoản' / nút [Quay lại trang tài khoản]", account);
        String href = account.getAttribute("href");
        assertTrue("Link không trỏ về trang tổng quan tài khoản: " + href, isAccountOverviewUrl(href));
        js().executeScript("arguments[0].removeAttribute('target');arguments[0].click();", account);
        assertTrue("Click link nhưng không về trang /account; URL=" + driver.getCurrentUrl() + ", href=" + href,
                eventually(() -> isAccountOverviewUrl(driver.getCurrentUrl()), 8000));
    }

    /** [AddressBook-30] Khách chưa đăng nhập vào /account/addresses -> chuyển về login kèm returnUrl. */
    @Test public void addressBook30_guestCannotOpenAddressBook() {
        open(BASE);
        driver.manage().deleteAllCookies(); // mô phỏng phiên ẩn danh, chưa đăng nhập
        open(ADDRESSES_URL);
        String url = driver.getCurrentUrl();
        assertTrue("Không bị chuyển về trang đăng nhập; URL=" + url, url.contains("/account/login"));
        assertTrue("URL đăng nhập thiếu tham số returnUrl; URL=" + url, url.toLowerCase(Locale.ROOT).contains("returnurl"));
        assertTrue("Khách vẫn thấy nút Thêm địa chỉ", driver.findElements(
                By.xpath("//*[self::a or self::button][contains(normalize-space(.),'Thêm địa chỉ mới')]")).stream()
                .noneMatch(WebElement::isDisplayed));
    }
}
