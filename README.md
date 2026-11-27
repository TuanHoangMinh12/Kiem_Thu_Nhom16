# Kiem_Thu_Nhom16

📑 [Group16_Kicap  ↗](https://docs.google.com/spreadsheets/d/1HAOZP0kDQvTGs2qv71Q9bZUtfipMwK7T/edit?usp=sharing&ouid=116737389152211292574&rtpof=true&sd=true)

# README – HƯỚNG DẪN CÀI ĐẶT VÀ CHẠY AUTOMATION TESTING PROJECT - GROUP16

**Nhóm 16 – Kiểm thử website Kicap.vn**

**Công nghệ:** Java 17, Selenium WebDriver, JUnit 4, Maven, IntelliJ IDEA.

**Phạm vi:** 75 Test Case thuộc 3 chức năng: Chi tiết sản phẩm, Phiên bản sản phẩm và Thanh toán.

## 1. Cài đặt

- Cài đặt **JDK 17, IntelliJ IDEA và Google Chrome**.
- Mở thư mục project `Automation Testing Project - Group 16` trong IntelliJ IDEA.
- Sử dụng **Maven → Reload All Maven Projects** để tải thư viện.
- Chọn **Project SDK: JDK 17** và thực hiện **Build → Rebuild Project**.

## 2. Cấu hình

Tạo hoặc chỉnh sửa file `kicap-test.properties` trong thư mục `Automation Testing Project - Group 16`:

productUrl=https://kicap.vn/cidoo-qk75
variantUrl=https://kicap.vn/weikav-nut75
availableProductUrl=https://kicap.vn/cidoo-qk75
availableVariantUrl=https://kicap.vn/cidoo-qk75
colorAvailableUrl=https://kicap.vn/cidoo-qk75
preorderUrl=https://kicap.vn/weikav-nut75
over800kAvailableUrl=https://kicap.vn/cidoo-qk75

allowRealOrders=false

actionDelayMs=200

Trong **Run → Edit Configurations**, thiết lập:
- **Test Class:** `ASM8TestSuite`
- **JRE:** Java 17
- **Working directory:** `$MODULE_WORKING_DIR$` (trỏ đến thư mục `Automation Testing Project - Group 16`).

## 3. Chạy project

**Cách 1: Chạy bằng IntelliJ IDEA**

1. Mở file `ASM8TestSuite.java`.
2. Nhấn chuột phải và chọn **Run 'ASM8TestSuite'**.
3. Chờ Test Suite hoàn thành và xem kết quả.

**Cách 2: Chạy bằng Maven**

Mở Terminal tại thư mục `Automation Testing Project - Group 16` và nhập:

```bash
mvn test -Dtest=ASM8TestSuite
```
