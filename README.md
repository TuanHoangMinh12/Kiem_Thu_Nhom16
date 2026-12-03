# Kiem_Thu_Nhom16

📑 [Group16_Kicap ↗](https://docs.google.com/spreadsheets/d/1HAOZP0kDQvTGs2qv71Q9bZUtfipMwK7T/edit?usp=sharing&ouid=116737389152211292574&rtpof=true&sd=true)

## README – HƯỚNG DẪN CÀI ĐẶT VÀ CHẠY AUTOMATION TESTING PROJECT - GROUP16

**Dự án:** Nhóm 16 tự động hóa kiểm thử giao diện và luồng mua sắm trên [Kicap.vn](https://kicap.vn/).

**Công nghệ:** Java 17, Selenium WebDriver, JUnit 4, Maven, IntelliJ IDEA và Google Chrome.

**Thành viên và phạm vi:**

| Thành viên | Chức năng | Test Suite |
| --- | --- | --- |
| Hoàng Minh Tuấn – 21130600 | Chi tiết sản phẩm, Phiên bản sản phẩm, Thanh toán | `ASM8TestSuite` – 75 ca |
| Nguyễn Trần Thanh Phong | Giỏ hàng, Tìm kiếm và Lọc, Sổ địa chỉ | `PhongTestSuite` – 90 ca |

**Thư mục:** Trong `Automation Testing Project - Group 16/`, mã test nằm ở `src/test/java/`; `pom.xml` và `kicap-test.properties` nằm ở cấp gốc của module.

## 1. Cài đặt

- Cài **JDK 17**, **Google Chrome** và **IntelliJ IDEA**. Cài **Maven** nếu chạy bằng Terminal.
- Mở `pom.xml` trong thư mục `Automation Testing Project - Group 16`, chọn **Project SDK: JDK 17** và **Maven → Reload All Maven Projects**.

## 2. Cấu hình

Kiểm tra `kicap-test.properties` cùng cấp với `pom.xml`:

```properties
productUrl=https://kicap.vn/cidoo-qk75
variantUrl=https://kicap.vn/weikav-nut75
availableProductUrl=https://kicap.vn/cidoo-qk75
availableVariantUrl=https://kicap.vn/cidoo-qk75
colorAvailableUrl=https://kicap.vn/cidoo-qk75
preorderUrl=https://kicap.vn/weikav-nut75
over800kAvailableUrl=https://kicap.vn/cidoo-qk75
allowRealOrders=false
actionDelayMs=200
```

Trong **Run → Edit Configurations**, chọn **JRE: Java 17** và **Working directory** là thư mục chứa `pom.xml`.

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

## 4. Xem Test Report và ảnh minh chứng

- **Kết quả chạy:** cửa sổ **Run** của IntelliJ hoặc `target/surefire-reports/` sau khi chạy Maven.
- **Ảnh minh chứng:** thư mục `Envidence - Group16/`. Bảng tổng hợp ở tab **TestReport** trong link **Group16_Kicap** ở đầu trang.
- **Kết quả tham chiếu:** Phần Tuấn ngày 28/11/2026 có **37 Pass, 13 Fail, 25 Ignored** trên 75 ca.
