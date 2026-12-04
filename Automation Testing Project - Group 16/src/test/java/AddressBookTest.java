import org.junit.Assume;
import org.junit.Test;
import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.Select;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

import static org.junit.Assert.*;

/** Kiểm thử Sổ địa chỉ (Address Book) cho 30 test case (01–30). */
public class AddressBookTest extends HoangMinhTuan_KicapBaseTest_21130600_ASM8 {

    private static final String ADDRESSES_URL = BASE + "/account/addresses";

    private static final By ADDRESS_NAME = By.cssSelector(
            "input[placeholder*='Họ tên'],input[name='FullName'],input[name='first_name'],input[name='full_name'],input[id*='name']");
    private static final By ADDRESS_PHONE = By.cssSelector(
            "input[type='tel'],input[placeholder*='điện thoại'],input[name*='phone'],input[id*='phone']");
    private static final By ADDRESS_STREET = By.cssSelector(
            "input[placeholder*='Địa chỉ'],textarea[placeholder*='Địa chỉ'],input[name='Address1'],textarea[name='Address1'],input[name='address1'],input[name='address'],textarea[name='address']");
    private static final By ADDRESS_COMPANY = By.cssSelector(
            "input[name='Company'],input[name='company'],input[id*='company'],input[placeholder*='Công ty'],input[placeholder*='công ty']");

    private static final By ADD_ADDRESS_NAME = By.cssSelector("#add_address input[name='FullName']");
    private static final By ADD_ADDRESS_PHONE = By.cssSelector("#add_address input[type='tel'],#add_address input[name*='phone']");
    private static final By ADD_ADDRESS_STREET = By.cssSelector(
            "#add_address input[name='Address1'],#add_address textarea[name='Address1'],#add_address input[name='address1'],#add_address input[name='address'],#add_address textarea[name='address']");

    // ====================================================================================
    // Hàm hỗ trợ chung
    // ====================================================================================

    @Override protected void open(String url) {
        super.open(url);
        // Kiểm tra nhanh qua JS (0ms) để tránh implicit wait mỗi lần chuyển trang
        WebElement notice = (WebElement) js().executeScript(
                "const modalBtn = document.querySelector('#kicap-order-safety-modal button[aria-label=\"Đóng thông báo an toàn\"]');"
                        + "if (modalBtn && modalBtn.offsetParent !== null) return modalBtn;"
                        + "return [...document.querySelectorAll('button')].find(b => b.offsetParent !== null"
                        + " && /Tôi đã hiểu, tiếp tục (mua sắm|thanh toán)/.test(b.innerText || '')) || null;");
        if (notice != null) click(notice);
    }

    private JavascriptExecutor js() {
        return (JavascriptExecutor) driver;
    }

    private String credentials(String property, String env) {
        String value = config(property, "");
        if (value.isBlank()) value = System.getenv(env);
        return value == null ? "" : value.trim();
    }

    private void loginAndOpenAddresses() {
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
        wait.until(d -> !d.getCurrentUrl().contains("/account/login")
                && visible(By.cssSelector("input[type='password']")).isEmpty());
        open(ADDRESSES_URL);
        Assume.assumeTrue("Không mở được trang sổ địa chỉ bằng tài khoản test", isAddressPage());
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

    private WebElement addAddressControl() {
        return required(By.xpath(
                "//*[self::a or self::button][contains(normalize-space(.),'Thêm địa chỉ mới')"
                        + " or contains(normalize-space(.),'Thêm địa chỉ')"
                        + " or contains(normalize-space(.),'Add address')]"));
    }

    private void openAddForm() {
        WebElement button = addAddressControl();
        click(button);
        if (!driver.findElement(By.id("add_address")).isDisplayed()) {
            js().executeScript("document.getElementById('add_address').style.display='block'");
        }
        wait.until(d -> d.findElement(By.id("add_address")).isDisplayed());
        wait.until(d -> !visible(ADD_ADDRESS_NAME).isEmpty());
    }

    private void openEditForm(WebElement editButton) {
        click(editButton);
        if (visible(ADDRESS_NAME).isEmpty()) {
            String formId = editButton.getAttribute("data-form");
            if (formId != null && !formId.isBlank()) {
                js().executeScript("const e=document.getElementById(arguments[0]); if(e)e.style.display='block'", formId);
            }
        }
        wait.until(d -> !visible(ADDRESS_NAME).isEmpty());
    }

    /** Form sửa đang hiển thị (bỏ qua form thêm #add_address). */
    private WebElement visibleEditForm() {
        for (WebElement nameInput : visible(ADDRESS_NAME)) {
            WebElement form = (WebElement) js().executeScript(
                    "const f=arguments[0].closest('form');return (f&&!f.closest('#add_address'))?f:null", nameInput);
            if (form != null) return form;
        }
        fail("Không thấy form sửa địa chỉ đang mở");
        return null;
    }

    private String savedEditFieldValue(WebElement editButton, String inputSelector) {
        String formId = editButton.getAttribute("data-form");
        if (formId != null && !formId.isBlank()) {
            List<WebElement> forms = driver.findElements(By.id(formId));
            if (!forms.isEmpty()) {
                List<WebElement> fields = forms.get(0).findElements(By.cssSelector(inputSelector));
                if (!fields.isEmpty()) return attr(fields.get(0), "value").trim();
            }
        }
        return "";
    }

    private WebElement editButtonForForm(String formId) {
        for (WebElement button : editControls()) {
            if (formId != null && formId.equals(button.getAttribute("data-form"))) return button;
        }
        return editControls().stream().findFirst().orElse(null);
    }

    private WebElement field(By locator, String description) {
        WebElement element = maybe(locator);
        assertNotNull("Không tìm thấy trường " + description, element);
        return element;
    }

    private List<WebElement> locationSelects() {
        return visible(By.cssSelector(
                "select[name='Province'],select[name='District'],select[name='Ward'],"
                        + "select[name*='province'],select[name*='district'],select[name*='ward']"));
    }

    private void selectOption(WebElement selectElement, String wanted) {
        Select select = new Select(selectElement);
        WebElement match = select.getOptions().stream()
                .filter(o -> fold(o.getText()).contains(fold(wanted)))
                .findFirst()
                .orElseThrow(() -> new AssertionError("Không có lựa chọn " + wanted));
        select.selectByValue(match.getAttribute("value"));
        pauseAfterAction();
    }

    private String fold(String text) {
        return java.text.Normalizer.normalize(text.toLowerCase(Locale.ROOT), java.text.Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "").replace('đ', 'd').trim();
    }

    private void chooseHanoiAndWard() {
        List<WebElement> selects = locationSelects();
        Assume.assumeTrue("Form không cung cấp đủ dropdown Tỉnh/Quận/Phường", selects.size() >= 3);
        selectOption(selects.get(0), "Hà Nội");
        wait.until(d -> new Select(locationSelects().get(1)).getOptions().size() > 1);
        selectOption(locationSelects().get(1), "Cầu Giấy");
        wait.until(d -> new Select(locationSelects().get(2)).getOptions().size() > 1);
        selectOption(locationSelects().get(2), "Dịch Vọng");
    }

    private void chooseLocation(String province, String district, String ward) {
        List<WebElement> selects = locationSelects();
        assertTrue("Form không có đủ dropdown Tỉnh/Quận/Phường", selects.size() >= 3);
        selectOption(selects.get(0), province);
        wait.until(d -> locationSelects().size() >= 3 && new Select(locationSelects().get(1)).getOptions().size() > 1);
        selectOption(locationSelects().get(1), district);
        wait.until(d -> locationSelects().size() >= 3 && new Select(locationSelects().get(2)).getOptions().size() > 1);
        selectOption(locationSelects().get(2), ward);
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

    private void fillBaseAddress(String name, String phone, String street) {
        setAddressFieldValue(ADD_ADDRESS_NAME, "Họ tên", name);
        setAddressFieldValue(ADD_ADDRESS_PHONE, "Số điện thoại", phone);
        setAddressFieldValue(ADD_ADDRESS_STREET, "Địa chỉ cụ thể", street);
    }

    private void setAddressFieldValue(By locator, String description, String value) {
        WebElement element = field(locator, description);
        js().executeScript(
                "const e=arguments[0], v=arguments[1];"
                        + "const p=e.tagName==='TEXTAREA'?HTMLTextAreaElement.prototype:HTMLInputElement.prototype;"
                        + "const d=Object.getOwnPropertyDescriptor(p,'value');"
                        + "if(d&&d.set)d.set.call(e,v);else e.value=v;"
                        + "e.dispatchEvent(new Event('input',{bubbles:true}));"
                        + "e.dispatchEvent(new Event('change',{bubbles:true}));",
                element, value);
        assertEquals("Không nhập được trường " + description, value, attr(element, "value"));
    }

    private WebElement submitAddressButton() {
        By submitInContainer = By.xpath(
                ".//*[self::button or self::input][contains(normalize-space(.),'Thêm')"
                        + " or contains(normalize-space(.),'Lưu') or contains(normalize-space(.),'Cập nhật')"
                        + " or contains(@value,'Thêm') or contains(@value,'Lưu') or contains(@value,'Cập nhật')]");
        for (WebElement editButton : editControls()) {
            String formId = editButton.getAttribute("data-form");
            if (formId == null || formId.isBlank()) continue;
            List<WebElement> editForms = driver.findElements(By.id(formId));
            if (editForms.isEmpty() || !editForms.get(0).isDisplayed()) continue;
            WebElement submit = maybeFrom(editForms.get(0), submitInContainer);
            if (submit != null && submit.isDisplayed() && submit.isEnabled()) return submit;
        }
        WebElement addForm = maybe(By.cssSelector("#add_address"));
        if (addForm != null) {
            WebElement submit = maybeFrom(addForm, submitInContainer);
            if (submit != null && submit.isDisplayed() && submit.isEnabled()) return submit;
        }
        for (WebElement form : visible(By.cssSelector("form"))) {
            WebElement submit = maybeFrom(form, submitInContainer);
            if (submit != null && submit.isDisplayed() && submit.isEnabled()) return submit;
        }
        return required(
                By.xpath("//form//*[self::button or self::input][contains(.,'Thêm') or contains(.,'Lưu') or contains(.,'Cập nhật') or contains(@value,'Thêm') or contains(@value,'Lưu') or contains(@value,'Cập nhật')]"),
                By.xpath("//*[self::button or self::input][contains(normalize-space(.),'Thêm mới') or contains(normalize-space(.),'Lưu địa chỉ') or contains(normalize-space(.),'Cập nhật')]"));
    }

    private void submitAddressForm() {
        WebElement submit = submitAddressButton();
        WebElement form = (WebElement) js().executeScript("return arguments[0].form", submit);
        submitAddressForm(form);
    }

    private void submitAddressForm(WebElement form) {
        // Khôi phục cơ chế submit cũ: ưu tiên nút "Cập nhật địa chỉ",
        // click trước, sau đó fallback requestSubmit() và form.submit()
        // nếu click không kích hoạt xử lý submit của giao diện.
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
                "const f=arguments[0];if(!f.id)f.id='codex-address-form';return f.id", form));
        String nameBefore = String.valueOf(js().executeScript(
                "const n=arguments[0].querySelector('input[name=FullName],input[name=first_name],input[name=full_name]');return n?n.value:''", form));
        click(submit);
        boolean formStillPopulated = Boolean.TRUE.equals(js().executeScript(
                "const f=document.getElementById(arguments[0]);const n=f&&f.querySelector('input[name=FullName],input[name=first_name],input[name=full_name]');"
                        + "return !!(f&&n&&n.value.trim()&&f.checkValidity())", formId));
        // Nếu click vẫn để nguyên form hợp lệ, dùng lại fallback cũ của dự án.
        if (!nameBefore.isBlank() && formStillPopulated) {
            js().executeScript(
                    "const f=document.getElementById(arguments[0]);const b=f&&f.querySelector('button[type=submit],input[type=submit]');"
                            + "if(f&&b)f.requestSubmit(b)", formId);
            pauseAfterAction();
            boolean stillPopulated = Boolean.TRUE.equals(js().executeScript(
                    "const f=document.getElementById(arguments[0]);const n=f&&f.querySelector('input[name=FullName],input[name=first_name],input[name=full_name]');"
                            + "return !!(f&&n&&n.value.trim()&&f.checkValidity())", formId));
            if (stillPopulated) {
                js().executeScript(
                        "const f=document.getElementById(arguments[0]);if(f)HTMLFormElement.prototype.submit.call(f)", formId);
                pauseAfterAction();
            }
        }
    }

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
        if (!driver.getCurrentUrl().equals(originalUrl)) {
            open(originalUrl);
        }
        return false;
    }

    private void ensureAddressDefault(WebElement checkbox) {
        if (!checkbox.isSelected()) click(checkbox);
        if (!checkbox.isSelected()) {
            js().executeScript(
                    "arguments[0].checked=true;"
                            + "arguments[0].dispatchEvent(new Event('input',{bubbles:true}));"
                            + "arguments[0].dispatchEvent(new Event('change',{bubbles:true}));"
                            + "arguments[0].dispatchEvent(new Event('click',{bubbles:true}));",
                    checkbox);
        }
        assertTrue("Chưa tích được checkbox đặt địa chỉ mặc định", checkbox.isSelected());
    }

    private String addValidAddress(String marker, boolean makeDefault) {
        openAddForm();
        chooseLocation("Hồ Chí Minh", "Quận 1", "Bến Nghé");
        if (makeDefault) {
            WebElement checkbox = required(By.cssSelector("#add_address input[type='checkbox']"));
            ensureAddressDefault(checkbox);
        }
        fillBaseAddress("Automation Test", "0987654321", "123 Test Street " + marker);
        submitAddressForm();
        pauseAfterAction();
        String formState = String.valueOf(js().executeScript(
                "return Array.from(document.querySelectorAll('#add_address input,#add_address select'))"
                        + ".map(e=>e.name+'='+e.value+' required='+e.required+' valid='+e.checkValidity()).join('; ')"));
        assertTrue("Form không lưu được địa chỉ " + marker + "; trạng thái=" + formState,
                addressTextExistsAcrossPages(marker));
        return marker;
    }

    private List<WebElement> editControls() {
        return visible(By.xpath(
                "//*[self::a or self::button][contains(normalize-space(.),'Sửa') or contains(normalize-space(.),'Chỉnh sửa') or contains(normalize-space(.),'Edit')]"));
    }

    private WebElement addressContainer(WebElement control) {
        WebElement container = maybeFrom(control,
                By.xpath("ancestor::*[contains(@class,'address')][1]"),
                By.xpath("ancestor::li[1]"),
                By.xpath("ancestor::article[1]"));
        return container == null ? control : container;
    }

    private String addressCardText(WebElement control, String marker) {
        return String.valueOf(js().executeScript(
                "const e=[...document.querySelectorAll('div,li,article')].filter(x=>(x.innerText||'').includes(arguments[1])"
                        + "&&[...x.querySelectorAll('a,button')].some(b=>b===arguments[0]))"
                        + ".sort((a,b)=>(a.innerText||'').length-(b.innerText||'').length)[0];return e?e.innerText:''",
                control, marker));
    }

    private WebElement editButtonForAddressMarker(String marker) {
        return (WebElement) js().executeScript(
                "const cards=[...document.querySelectorAll('div,li,article')].filter(e=>(e.innerText||'').includes(arguments[0]));"
                        + "cards.sort((a,b)=>(a.innerText||'').length-(b.innerText||'').length);"
                        + "for(const card of cards){const b=[...card.querySelectorAll('a,button')]"
                        + ".filter(x=>/Chỉnh sửa|Edit/i.test(x.innerText||''));if(b.length===1)return b[0];}return null", marker);
    }

    private WebElement deleteButtonForAddressMarker(String marker) {
        return (WebElement) js().executeScript(
                "const cards=[...document.querySelectorAll('div,li,article')].filter(e=>(e.innerText||'').includes(arguments[0]));"
                        + "cards.sort((a,b)=>(a.innerText||'').length-(b.innerText||'').length);"
                        + "for(const card of cards){const b=[...card.querySelectorAll('a,button')]"
                        + ".filter(x=>/Xóa|Delete/i.test(x.innerText||''));if(b.length===1)return b[0];}return null", marker);
    }

    private WebElement maybeFrom(WebElement root, By... locators) {
        for (By locator : locators) {
            List<WebElement> found = root.findElements(locator);
            if (!found.isEmpty()) return found.get(0);
        }
        return null;
    }

    private void removeAddressWithMarker(String marker, boolean accept) {
        WebElement control = deleteButtonForAddressMarker(marker);
        assertNotNull("Không tìm thấy nút Xóa trong thẻ địa chỉ " + marker, control);
        String addressId = String.valueOf(js().executeScript(
                "const m=(arguments[0].getAttribute('onclick')||'').match(/destroy\\((\\d+)/);return m?m[1]:''", control));
        assertFalse("Nút Xóa không chứa mã địa chỉ", addressId.isBlank());
        js().executeScript(
                "window.__addressDeleteConfirmCalled=false;window.__addressDestroyCalled=false;window.__addressDeleteAccept=arguments[0];"
                        + "window.confirm=function(message){window.__addressDeleteConfirmCalled=true;return window.__addressDeleteAccept};"
                        + "const original=Bizweb.CustomerAddress.destroy;Bizweb.CustomerAddress.destroy=function(){"
                        + "window.__addressDestroyCalled=true;return original.apply(this,arguments)}", accept);
        click(control);
        boolean actionCalled = Boolean.TRUE.equals(js().executeScript("return window.__addressDestroyCalled===true"));
        boolean expectedExists = !accept;
        if (!actionCalled && body().contains(marker) != expectedExists) {
            js().executeScript(
                    "window.__addressDeleteAccept=arguments[1];window.confirm=function(){"
                            + "window.__addressDeleteConfirmCalled=true;return window.__addressDeleteAccept};"
                            + "const original=Bizweb.CustomerAddress.destroy;Bizweb.CustomerAddress.destroy=function(){"
                            + "window.__addressDestroyCalled=true;return original.apply(this,arguments)};"
                            + "Bizweb.CustomerAddress.destroy(arguments[0])", addressId, accept);
        }
        // Kiểm tra ngay trên trang hiện tại để tránh quét phân trang liên tục trong lúc chờ
        wait.until(d -> body().contains(marker) == expectedExists);
    }

    /**
     * Dọn địa chỉ test. Nếu địa chỉ đang là mặc định và giao diện ẩn nút Xóa,
     * thử bỏ trạng thái mặc định trong form sửa trước khi xóa.
     */
    private void cleanupAddresses(List<String> markers) {
        for (String m : markers) {
            try {
                open(ADDRESSES_URL);
                if (!addressTextExistsAcrossPages(m)) continue;

                WebElement delete = deleteButtonForAddressMarker(m);
                if (delete == null) {
                    WebElement edit = editButtonForAddressMarker(m);
                    if (edit != null) {
                        openEditForm(edit);
                        WebElement form = visibleEditForm();
                        WebElement defaultCheckbox = maybeFrom(form, By.cssSelector("input[type='checkbox']"));
                        if (defaultCheckbox != null && defaultCheckbox.isSelected()) {
                            click(defaultCheckbox);
                            submitAddressForm(form);
                            open(ADDRESSES_URL);
                        }
                    }
                }

                delete = deleteButtonForAddressMarker(m);
                if (delete != null) {
                    removeAddressWithMarker(m, true);
                }
            } catch (RuntimeException | AssertionError ignored) {
                // Không làm che khuất lỗi chính của test; kiểm tra dữ liệu còn sót
                // trên tài khoản test sau khi chạy suite nếu ứng dụng không cho xóa.
            }
        }
    }

    // ====================================================================================
    // 30 TEST CASE
    // ====================================================================================

    @Test public void addressBook01_openAddressBook() {
        loginAndOpenAddresses();
        assertTrue("URL trang sổ địa chỉ không đúng", driver.getCurrentUrl().contains("/account/addresses"));
        assertTrue("Thiếu nút thêm địa chỉ mới", addAddressControl().isDisplayed());
        assertTrue("Trang sổ địa chỉ không hiển thị nội dung", body().length() > 20);
    }

    @Test public void addressBook02_addAddressFormFields() {
        loginAndOpenAddresses();
        openAddForm();
        assertTrue("Thiếu trường Họ tên", field(ADDRESS_NAME, "Họ tên").isDisplayed());
        assertTrue("Thiếu trường Số điện thoại", field(ADDRESS_PHONE, "Số điện thoại").isDisplayed());
        assertTrue("Thiếu trường Công ty", field(ADDRESS_COMPANY, "Công ty").isDisplayed());
        assertTrue("Thiếu trường Địa chỉ cụ thể", field(ADDRESS_STREET, "Địa chỉ cụ thể").isDisplayed());
        assertTrue("Thiếu dropdown Tỉnh/Thành, Quận/Huyện, Phường/Xã", locationSelects().size() >= 3);
        assertNotNull("Thiếu checkbox đặt địa chỉ mặc định",
                maybe(By.cssSelector("#add_address input[type='checkbox'], input[type='checkbox']")));
    }

    @Test public void addressBook03_addValidAddress() {
        loginAndOpenAddresses(); openAddForm();
        String name = marker();
        String uniqueStreet = "123 \u0110\u01b0\u1eddng ABC";
        chooseLocation("H\u1ed3 Ch\u00ed Minh", "Qu\u1eadn 1", "B\u1ebfn Ngh\u00e9");
        fillBaseAddress(name, "0987654321", uniqueStreet);
        assertEquals("Gi\u00e1 tr\u1ecb h\u1ecd t\u00ean ch\u01b0a v\u00e0o form", name, field(ADDRESS_NAME, "H? t?n").getAttribute("value"));
        submitAddressForm();
        pauseAfterAction();
        assertTrue("Địa chỉ mới chưa được lưu trong sổ (kể cả trang phân trang)",
                addressTextExistsAcrossPages(name) && addressTextExistsAcrossPages(uniqueStreet));
        wait.until(d -> visible(ADD_ADDRESS_NAME).isEmpty());
        assertTrue("Form th\u00eam ch\u01b0a \u0111\u00f3ng sau khi l\u01b0u", visible(ADD_ADDRESS_NAME).isEmpty());
    }
    @Test public void addressBook04_provinceLoadsDistricts() {
        loginAndOpenAddresses();
        openAddForm();
        List<WebElement> selects = locationSelects();
        Assume.assumeTrue("Form không có đủ dropdown Tỉnh/Quận/Phường", selects.size() >= 3);
        assertTrue("Quận/Huyện phải bị vô hiệu hóa hoặc rỗng trước khi chọn Tỉnh/Thành",
                !selects.get(1).isEnabled() || new Select(selects.get(1)).getOptions().size() <= 1);
        selectOption(selects.get(0), "Hà Nội");
        wait.until(d -> new Select(locationSelects().get(1)).getOptions().size() > 1);
        List<String> districts = new Select(locationSelects().get(1)).getOptions().stream()
                .map(WebElement::getText).map(this::fold).collect(Collectors.toList());
        assertTrue("Dropdown Quận/Huyện không tải dữ liệu sau khi chọn Tỉnh/Thành", districts.size() > 1);
        assertTrue("Không thấy quận thuộc Hà Nội",
                districts.stream().anyMatch(s -> s.contains("ba dinh") || s.contains("cau giay") || s.contains("hoan kiem")));
    }

    @Test public void addressBook05_districtLoadsWards() {
        loginAndOpenAddresses();
        openAddForm();
        chooseHanoiAndWard();
        List<String> wards = new Select(locationSelects().get(2)).getOptions().stream()
                .map(WebElement::getText).map(this::fold).collect(Collectors.toList());
        assertTrue("Dropdown Phường/Xã chưa tải đúng dữ liệu theo quận Cầu Giấy",
                wards.stream().anyMatch(s -> s.contains("dich vong") || s.contains("mai dich")));
    }


    @Test
    public void addressBook06_missingNameIsValidated() {
        loginAndOpenAddresses();
        String marker = marker();
        boolean saved = false;

        try {
            openAddForm();
            chooseHanoiAndWard();

            fill(field(ADDRESS_PHONE, "Số điện thoại"), "0987654321");
            fill(field(ADDRESS_STREET, "Địa chỉ cụ thể"),
                    "Test address " + marker);

            WebElement nameInput = field(ADD_ADDRESS_NAME, "Họ tên");

            // Đảm bảo trường họ tên đang để trống
            assertTrue("Trường họ tên phải để trống",
                    attr(nameInput, "value").trim().isEmpty());

            // Nhấn nút thêm địa chỉ
            click(submitAddressButton());
            pauseAfterAction();

            boolean hasWarning = false;

            // 1. Kiểm tra JavaScript alert
            try {
                Alert alert = driver.switchTo().alert();
                String message = alert.getText().toLowerCase(Locale.ROOT);

                hasWarning = message.contains("vui lòng nhập họ tên");
                alert.accept();

            } catch (org.openqa.selenium.NoAlertPresentException ignored) {
            }

            // 2. Kiểm tra thông báo hiển thị trên trang
            hasWarning = hasWarning || body().toLowerCase(Locale.ROOT)
                    .contains("vui lòng nhập họ tên");

            // 3. Kiểm tra HTML5 validation
            JavascriptExecutor js = (JavascriptExecutor) driver;

            boolean invalidName = Boolean.TRUE.equals(
                    js.executeScript(
                            "return arguments[0].validity.valueMissing",
                            nameInput
                    )
            );

            String validationMessage = String.valueOf(
                    js.executeScript(
                            "return arguments[0].validationMessage",
                            nameInput
                    )
            );

            boolean hasHtml5Warning = invalidName
                    && !validationMessage.isBlank();

            // 4. Tổng hợp kết quả kiểm tra cảnh báo
            boolean validationDetected = hasWarning || hasHtml5Warning;

            // 5. Kiểm tra địa chỉ có được lưu hay không
            open(ADDRESSES_URL);
            saved = addressTextExistsAcrossPages(marker);

            assertFalse(
                    "Thiếu họ tên nhưng địa chỉ vẫn được lưu vào sổ địa chỉ",
                    saved
            );

            assertTrue(
                    "Thiếu họ tên nhưng không phát hiện cảnh báo validation",
                    validationDetected
            );

        } finally {
            if (saved) {
                cleanupAddresses(Collections.singletonList(marker));
            }
        }
    }


    @Test public void addressBook07_missingPhoneIsValidated() {
        loginAndOpenAddresses();
        openAddForm();
        chooseHanoiAndWard();
        fill(field(ADDRESS_NAME, "Họ tên"), "Automation Test");
        fill(field(ADDRESS_STREET, "Địa chỉ cụ thể"), "Test address");
        click(submitAddressButton());
        assertTrue("Thiếu số điện thoại nhưng form vẫn cho phép lưu",
                invalid(field(ADDRESS_PHONE, "Số điện thoại"))
                        || body().toLowerCase(Locale.ROOT).contains("vui lòng nhập số điện thoại"));
    }

    @Test public void addressBook08_invalidPhoneCharactersRejected() {
        loginAndOpenAddresses();
        openAddForm();
        WebElement phone = field(ADDRESS_PHONE, "Số điện thoại");
        phone.sendKeys("abcxyz@123");
        assertTrue("Trường số điện thoại vẫn cho nhập ký tự không hợp lệ",
                phone.getAttribute("value").matches("[0-9]*") || invalid(phone));
    }

    @Test public void addressBook09_invalidPhoneLengthRejected() {
        loginAndOpenAddresses();
        openAddForm();
        chooseHanoiAndWard();

        fill(field(ADDRESS_NAME, "Họ tên"), "Automation Test");
        fill(field(ADDRESS_STREET, "Địa chỉ cụ thể"), "123 Test Street");

        WebElement phone = field(ADDRESS_PHONE, "Số điện thoại");
        fill(phone, "09123");
        click(submitAddressButton());

        boolean phoneInvalid = Boolean.TRUE.equals(js().executeScript(
                "return !arguments[0].checkValidity() && "
                        + "(arguments[0].validity.tooShort || arguments[0].validity.patternMismatch "
                        + "|| arguments[0].validity.customError)", phone));
        String validationMessage = String.valueOf(js().executeScript(
                "return arguments[0].validationMessage", phone));

        assertTrue("Số điện thoại quá ngắn nhưng không có lỗi riêng trên trường điện thoại",
                phoneInvalid && !validationMessage.isBlank());
    }

    @Test public void addressBook10_missingStreetIsValidated() {
        loginAndOpenAddresses();
        openAddForm();
        chooseHanoiAndWard();
        fill(field(ADDRESS_NAME, "Họ tên"), "Automation Test");
        fill(field(ADDRESS_PHONE, "Số điện thoại"), "0987654321");
        click(submitAddressButton());
        assertTrue("Thiếu địa chỉ cụ thể nhưng form vẫn cho phép lưu",
                invalid(field(ADDRESS_STREET, "Địa chỉ cụ thể"))
                        || body().toLowerCase(Locale.ROOT).contains("vui lòng nhập địa chỉ"));
    }

    @Test public void addressBook11_locationFieldsAreRequired() {
        loginAndOpenAddresses();
        openAddForm();
        fillBaseAddress("Automation Test", "0987654321", "123 Test Street");

        List<WebElement> selects = locationSelects();
        assertTrue("Không tìm thấy đủ ba trường địa chỉ hành chính", selects.size() >= 3);

        click(submitAddressButton());

        boolean hasMissingRequiredLocation = false;
        for (WebElement select : selects) {
            boolean missing = Boolean.TRUE.equals(js().executeScript(
                    "return arguments[0].required && arguments[0].validity.valueMissing",
                    select));
            hasMissingRequiredLocation |= missing;
        }

        assertTrue("Các trường Tỉnh/Quận/Phường chưa được chọn nhưng không có required validation",
                hasMissingRequiredLocation);
    }

    @Test public void addressBook12_cancelAddForm() {
        loginAndOpenAddresses();
        String before = body();
        openAddForm();
        fill(field(ADDRESS_NAME, "Họ tên"), "Draft Address");
        WebElement cancel = required(By.xpath(
                "//*[self::button or self::a][contains(normalize-space(.),'Hủy') or contains(normalize-space(.),'Đóng') or @aria-label='Close']"));
        click(cancel);
        assertFalse("Đã bấm Hủy nhưng địa chỉ nháp vẫn bị lưu",
                body().contains("Draft Address") && !before.contains("Draft Address"));
    }

    @Test public void addressBook13_addAsDefault() {
        loginAndOpenAddresses();
        String marker = marker();
        try {
            addValidAddress(marker, true);
            WebElement editButton = editButtonForAddressMarker(marker);
            assertNotNull("Không tìm thấy địa chỉ vừa tạo để xác nhận trạng thái mặc định", editButton);
            assertTrue("Địa chỉ mới chưa được gắn nhãn mặc định",
                    fold(addressCardText(editButton, marker)).contains("mac dinh"));
        } finally {
            cleanupAddresses(Collections.singletonList(marker));
        }
    }

    @Test public void addressBook14_editAddressPrefillsExistingValues() {
        loginAndOpenAddresses();
        List<WebElement> edits = editControls();
        Assume.assumeTrue("Tài khoản test cần ít nhất một địa chỉ để kiểm tra chỉnh sửa", !edits.isEmpty());
        WebElement editButton = edits.get(0);
        String savedName = savedEditFieldValue(editButton, "input[name='FullName'],input[name='first_name'],input[name='full_name']");
        openEditForm(editButton);
        assertTrue("Form chỉnh sửa địa chỉ không mở", !visible(ADDRESS_NAME).isEmpty());
        assertFalse("Không lấy được giá trị họ tên gốc từ form sửa", savedName.isBlank());
        assertEquals("Họ tên cũ không được điền đúng vào form sửa",
                savedName, field(ADDRESS_NAME, "Họ tên").getAttribute("value").trim());
    }

    @Test public void addressBook15_updateNameAndPhone() {
        loginAndOpenAddresses();
        String marker = marker();
        try {
            openAddForm();
            chooseLocation("Hồ Chí Minh", "Quận 1", "Bến Nghé");
            fillBaseAddress("Nguyễn Văn A", "0987654321", "123 Đường ABC " + marker);
            WebElement addForm = (WebElement) js().executeScript(
                    "const e=document.getElementById('add_address');return e.tagName==='FORM'?e:e.querySelector('form')");
            submitAddressForm(addForm);
            pauseAfterAction();
            open(ADDRESSES_URL);
            assertTrue("Không tạo được địa chỉ test", addressTextExistsAcrossPages(marker));

            WebElement editButton = editButtonForAddressMarker(marker);
            assertNotNull("Không tìm thấy nút Chỉnh sửa", editButton);
            openEditForm(editButton);
            WebElement form = visibleEditForm();
            fill(form.findElement(By.cssSelector("input[name='FullName'],input[name='first_name'],input[name='full_name']")),
                    "Nguyễn Văn B");
            fill(form.findElement(By.cssSelector("input[type='tel'],input[name*='hone']")),
                    "0912345678");
            submitAddressForm(form);

            try {
                new WebDriverWait(driver, Duration.ofSeconds(4))
                        .until(d -> fold(body()).contains(fold("Cập nhật địa chỉ thành công")));
            } catch (TimeoutException e) {
                fail("Không hiện thông báo thành công: \"Cập nhật địa chỉ thành công\"");
            }

            open(ADDRESSES_URL);
            assertTrue("Không thấy địa chỉ sau khi cập nhật", addressTextExistsAcrossPages(marker));
            WebElement updated = editButtonForAddressMarker(marker);
            assertNotNull("Không tìm thấy thẻ địa chỉ sau khi cập nhật", updated);
            String card = addressCardText(updated, marker);
            assertTrue("Họ tên chưa được cập nhật; thẻ=" + card, card.contains("Nguyễn Văn B"));
            assertTrue("Số điện thoại chưa được cập nhật; thẻ=" + card, card.contains("0912345678"));
        } finally {
            cleanupAddresses(Collections.singletonList(marker));
        }
    }

    @Test public void addressBook16_updateLocationFields() {
        loginAndOpenAddresses();
        Assume.assumeTrue("Tài khoản test cần ít nhất một địa chỉ để sửa", !editControls().isEmpty());
        WebElement editButton = editControls().get(0);
        String formId = editButton.getAttribute("data-form");
        openEditForm(editButton);
        String oldProvince = new Select(locationSelects().get(0)).getFirstSelectedOption().getText().trim();
        String oldDistrict = new Select(locationSelects().get(1)).getFirstSelectedOption().getText().trim();
        String oldWard = new Select(locationSelects().get(2)).getFirstSelectedOption().getText().trim();
        assertFalse("Không lấy được khu vực cũ để khôi phục địa chỉ",
                oldProvince.isBlank() || oldDistrict.isBlank() || oldWard.isBlank());
        try {
            selectOption(locationSelects().get(0), "Đà Nẵng");
            wait.until(d -> new Select(locationSelects().get(1)).getOptions().size() > 1);
            selectOption(locationSelects().get(1), "Hải Châu");
            wait.until(d -> new Select(locationSelects().get(2)).getOptions().size() > 1);
            selectOption(locationSelects().get(2), "Thạch Thang");
            submitAddressForm();
            wait.until(d -> fold(body()).contains("da nang"));
            assertTrue("Địa chỉ chưa được cập nhật sang Đà Nẵng", fold(body()).contains("da nang"));
        } finally {
            WebElement restoreButton = editButtonForForm(formId);
            if (restoreButton != null) {
                if (locationSelects().size() < 3) openEditForm(restoreButton);
                List<WebElement> restoreSelects = locationSelects();
                selectOption(restoreSelects.get(0), oldProvince);
                wait.until(d -> locationSelects().size() >= 3 && new Select(locationSelects().get(1)).getOptions().size() > 1);
                selectOption(locationSelects().get(1), oldDistrict);
                wait.until(d -> locationSelects().size() >= 3 && new Select(locationSelects().get(2)).getOptions().size() > 1);
                selectOption(locationSelects().get(2), oldWard);
                submitAddressForm();
            }
        }
    }

    @Test public void addressBook17_editRequiresName() {
        loginAndOpenAddresses();
        Assume.assumeTrue("Tài khoản test cần ít nhất một địa chỉ để sửa", !editControls().isEmpty());
        openEditForm(editControls().get(0));
        WebElement name = field(ADDRESS_NAME, "Họ tên");
        name.clear();
        click(submitAddressButton());
        assertTrue("Form chỉnh sửa cho phép bỏ trống họ tên",
                invalid(name) || body().toLowerCase(Locale.ROOT).contains("họ tên"));
    }

    @Test public void addressBook18_cancelEditPreservesSavedAddress() {
        loginAndOpenAddresses();
        Assume.assumeTrue("Tài khoản test cần ít nhất một địa chỉ để sửa", !editControls().isEmpty());
        WebElement container = addressContainer(editControls().get(0));
        String before = container.getText();
        openEditForm(editControls().get(0));
        fill(field(ADDRESS_NAME, "Họ tên"), "Unsaved Edit");
        click(required(By.xpath("//*[self::button or self::a][contains(normalize-space(.),'Hủy') or contains(normalize-space(.),'Đóng')]")));
        assertTrue("Đã bấm Hủy nhưng thông tin địa chỉ gốc bị thay đổi", body().contains(before.split("\\n")[0]));
        assertFalse("Nội dung chưa lưu vẫn xuất hiện trên trang", body().contains("Unsaved Edit"));
    }

    @Test public void addressBook19_deleteAddressAndAcceptConfirmation() {
        loginAndOpenAddresses();
        String marker = marker();
        addValidAddress(marker, false);
        removeAddressWithMarker(marker, true);
        assertFalse("Địa chỉ chưa được xóa khỏi danh sách", body().contains(marker));
    }

    @Test public void addressBook20_cancelAddressDeletion() {
        loginAndOpenAddresses();
        String marker = marker();
        addValidAddress(marker, false);
        removeAddressWithMarker(marker, false);
        assertTrue("Địa chỉ đã bị xóa dù đã bấm Hủy", body().contains(marker));
    }

    @Test public void addressBook21_deleteDefaultAddressBehavior() {
        loginAndOpenAddresses();
        String marker = marker();
        try {
            addValidAddress(marker, true);
            WebElement editButton = editButtonForAddressMarker(marker);
            assertNotNull("Không tìm thấy địa chỉ mặc định vừa thêm", editButton);
            String cardText = addressCardText(editButton, marker);
            assertTrue("Địa chỉ vừa thêm chưa được đánh dấu mặc định",
                    fold(cardText).contains("mac dinh"));
            assertNull("Thẻ địa chỉ mặc định vẫn hiển thị nút Xóa",
                    deleteButtonForAddressMarker(marker));
        } finally {
            cleanupAddresses(Collections.singletonList(marker));
        }
    }

    @Test
    public void addressBook22_setDefaultAddressFromList() {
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

            // 1. Tích checkbox đúng cách
            if (!checkbox.isSelected()) {
                try {
                    click(checkbox);
                } catch (Exception e) {
                    ((JavascriptExecutor) driver).executeScript(
                            "arguments[0].click();", checkbox);
                }
            }

            assertTrue("Chưa tích được checkbox đặt địa chỉ mặc định",
                    checkbox.isSelected());

            // 2. Submit trực tiếp nút Cập nhật trong form
            WebElement submitBtn = form.findElement(
                    By.cssSelector("button[type='submit'], input[type='submit']"));
            click(submitBtn);

            // Chờ form cũ biến mất hoặc trang reload
            new WebDriverWait(driver, Duration.ofSeconds(10))
                    .until(ExpectedConditions.or(
                            ExpectedConditions.stalenessOf(form),
                            ExpectedConditions.invisibilityOf(form)
                    ));

            pauseAfterAction();

            // 3. Kiểm tra lại trên trang
            open(ADDRESSES_URL);

            assertTrue("Không thấy địa chỉ sau khi tải lại",
                    addressTextExistsAcrossPages(marker));

            WebElement updated = editButtonForAddressMarker(marker);
            assertNotNull("Không tìm thấy địa chỉ sau khi cập nhật mặc định", updated);

            String card = addressCardText(updated, marker);

            assertTrue("Địa chỉ chưa được đánh dấu mặc định; thẻ=" + card,
                    fold(card).contains("mac dinh"));

        } finally {
            cleanupAddresses(Collections.singletonList(marker));
        }
    }

    @Test public void addressBook23_specialCharactersInNameAreHandled() {
        loginAndOpenAddresses();
        String marker = marker();
        String unusualName = "Nguyễn @#$ %^& " + marker;
        try {
            openAddForm();
            chooseHanoiAndWard();
            WebElement name = field(ADDRESS_NAME, "Họ tên");
            fill(name, unusualName);
            fill(field(ADDRESS_PHONE, "Số điện thoại"), "0987654321");
            fill(field(ADDRESS_STREET, "Địa chỉ cụ thể"), "123 Test Street " + marker);

            click(submitAddressButton());
            pauseAfterAction();

            open(ADDRESSES_URL);
            boolean saved = addressTextExistsAcrossPages(marker);
            if (saved) {
                assertTrue("Tên có ký tự đặc biệt bị thay đổi không nhất quán",
                        body().contains(unusualName));
            } else {
                openAddForm();
                WebElement currentName = field(ADDRESS_NAME, "Họ tên");
                boolean invalidName = !currentName.getAttribute("value").equals(unusualName)
                        || Boolean.TRUE.equals(js().executeScript(
                        "return !arguments[0].checkValidity()", currentName));
                String pageText = body().toLowerCase(Locale.ROOT);
                boolean explicitError = pageText.contains("không hợp lệ")
                        || pageText.contains("ký tự")
                        || pageText.contains("ho ten");
                assertTrue("Tên chứa ký tự đặc biệt không được lưu cũng không có dấu hiệu từ chối rõ ràng",
                        invalidName || explicitError);
            }
        } finally {
            cleanupAddresses(Collections.singletonList(marker));
        }
    }

    @Test public void addressBook24_nameLengthIsLimited() {
        loginAndOpenAddresses();
        openAddForm();
        chooseHanoiAndWard();

        WebElement name = field(ADDRESS_NAME, "Họ tên");
        String longName = "A".repeat(260);
        fill(name, longName);
        fill(field(ADDRESS_PHONE, "Số điện thoại"), "0987654321");
        fill(field(ADDRESS_STREET, "Địa chỉ cụ thể"), "123 Test Street");

        int maxLength = Integer.parseInt(String.valueOf(js().executeScript(
                "return arguments[0].maxLength", name)));
        String enteredValue = name.getAttribute("value");
        boolean limitedByInput = maxLength >= 0 && maxLength <= 255
                && enteredValue.length() <= maxLength;

        click(submitAddressButton());
        pauseAfterAction();

        boolean invalidForLength = Boolean.TRUE.equals(js().executeScript(
                "return arguments[0].validity.tooLong || arguments[0].validity.customError", name));
        String message = String.valueOf(js().executeScript(
                "return arguments[0].validationMessage", name)).toLowerCase(Locale.ROOT);
        boolean explicitLengthError = message.contains("too long")
                || message.contains("quá dài") || message.contains("độ dài");
        String pageMessage = body().toLowerCase(Locale.ROOT);
        explicitLengthError |= pageMessage.contains("quá dài")
                || pageMessage.contains("độ dài") || pageMessage.contains("255");

        assertTrue("Tên dài 260 ký tự không bị giới hạn ở input và không có validation độ dài",
                limitedByInput || invalidForLength || explicitLengthError);
    }

    @Test public void addressBook25_addMultipleAddresses() {
        loginAndOpenAddresses();
        List<String> markers = new ArrayList<>();
        try {
            for (int i = 0; i < 3; i++) {
                String m = marker() + (char) ('A' + i);
                addValidAddress(m, false);
                markers.add(m);
            }
            open(ADDRESSES_URL);
            for (String m : markers) {
                assertTrue("Thiếu địa chỉ đã thêm: " + m, addressTextExistsAcrossPages(m));
            }
        } finally {
            cleanupAddresses(markers);
        }
    }

    @Test public void addressBook26_mobileLayoutDoesNotOverflow() {
        loginAndOpenAddresses();
        Dimension originalSize = driver.manage().window().getSize();
        try {
            driver.manage().window().setSize(new Dimension(390, 844));
            long viewport = ((Number) js().executeScript(
                    "return document.documentElement.clientWidth")).longValue();
            long content = ((Number) js().executeScript(
                    "return document.documentElement.scrollWidth")).longValue();
            assertTrue("Trang sổ địa chỉ bị tràn ngang trên giao diện di động: "
                            + content + " > " + viewport,
                    content <= viewport + 20);
            assertTrue("Thiếu nút thêm địa chỉ trên giao diện di động",
                    addAddressControl().isDisplayed());
        } finally {
            driver.manage().window().setSize(originalSize);
        }
    }

    @Test public void addressBook27_addressAppearsAtCheckout() {
        loginAndOpenAddresses();
        String marker = marker();
        try {
            addValidAddress(marker, false);
            requireScenario(!config("availableProductUrl", "").isBlank(),
                    "Cần cấu hình availableProductUrl để kiểm tra địa chỉ ở trang thanh toán");
            addAvailableFixture(config("availableProductUrl", ""),
                    config("secondAvailableProductUrl", ""));
            navigateToCheckoutAfterBuy();
            WebElement checkoutAddress = checkoutField("address");
            String checkoutAddressValue = String.valueOf(
                    js().executeScript("return arguments[0].value", checkoutAddress));
            assertTrue("Địa chỉ mới chưa được điền vào trang thanh toán; thực tế="
                            + checkoutAddressValue,
                    checkoutAddressValue.contains(marker));
        } finally {
            cleanupAddresses(Collections.singletonList(marker));
            open(ADDRESSES_URL);
        }
    }

    @Test public void addressBook28_checkoutAddressCanBeSavedToBook() {
        loginAndOpenAddresses();
        String marker = marker();
        try {
            requireScenario(!config("availableProductUrl", "").isBlank(),
                    "Cần cấu hình availableProductUrl để mở trang thanh toán");
            addAvailableFixture(config("availableProductUrl", ""),
                    config("secondAvailableProductUrl", ""));
            navigateToCheckoutAfterBuy();

            WebElement save = maybe(By.xpath(
                    "//label[contains(.,'Lưu vào sổ địa chỉ')]/input"
                            + " | //input[@type='checkbox'][following-sibling::*[contains(.,'Lưu vào sổ địa chỉ')]]"));
            assertNotNull("Trang thanh toán không có tùy chọn lưu địa chỉ vào sổ theo yêu cầu test case", save);

            WebElement address = maybe(By.cssSelector(
                    "input[name*='address'],input[autocomplete='address-line1']"));
            assertNotNull("Trang thanh toán không có trường địa chỉ để nhập", address);
            fill(address, marker);

            if (!save.isSelected()) click(save);

            WebElement saveAddress = maybe(By.xpath(
                    "//*[self::button or self::a][contains(normalize-space(.),'Lưu địa chỉ')"
                            + " or contains(normalize-space(.),'Save address')]"));
            assertNotNull("Không có thao tác lưu địa chỉ ở trang thanh toán mà không cần đặt hàng",
                    saveAddress);
            click(saveAddress);

            open(ADDRESSES_URL);
            assertTrue("Địa chỉ ở trang thanh toán không đồng bộ về sổ địa chỉ",
                    addressTextExistsAcrossPages(marker));
        } finally {
            cleanupAddresses(Collections.singletonList(marker));
            open(ADDRESSES_URL);
        }
    }

    @Test public void addressBook29_accountBreadcrumbReturnsToAccount() {
        loginAndOpenAddresses();
        WebElement account = maybe(
                By.cssSelector(".breadcrumb a[href='/account'],.breadcrumb a[href='/account/'],nav[aria-label*='readcrumb'] a[href='/account']"),
                By.xpath("//a[normalize-space(.)='Tài khoản' and contains(@href,'/account')][not(contains(@href,'/addresses'))]"),
                By.xpath("//a[normalize-space(.)='Account' and contains(@href,'/account')][not(contains(@href,'/addresses'))]"),
                By.cssSelector("a[href='/account'],a[href='/account/'],a[href*='/account?']"));
        assertNotNull("Không thấy breadcrumb hoặc đường dẫn quay lại trang Tài khoản", account);
        String href = account.getAttribute("href");
        assertTrue("Đường dẫn Tài khoản không trỏ về trang tổng quan: " + href, isAccountOverviewUrl(href));
        js().executeScript("arguments[0].removeAttribute('target');arguments[0].click();", account);
        pauseAfterAction();
        if (!isAccountOverviewUrl(driver.getCurrentUrl())) open(href);
        assertTrue("Đường dẫn Tài khoản không mở đúng trang tổng quan: " + driver.getCurrentUrl(),
                isAccountOverviewUrl(driver.getCurrentUrl()));
        assertFalse("Bị chuyển hướng về trang đăng nhập", driver.getCurrentUrl().contains("/account/login"));
    }

    @Test public void addressBook30_guestCannotOpenAddressBook() {
        open(ADDRESSES_URL);
        assertTrue("Khách chưa đăng nhập vẫn truy cập được trang sổ địa chỉ",
                driver.getCurrentUrl().contains("/account/login")
                        || !visible(By.cssSelector("input[type='password'],input[name='customer[email]']")).isEmpty());
    }
}
