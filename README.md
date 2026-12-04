# Kiem_Thu_Nhom16

📑 [Group16_Kicap ↗](https://drive.google.com/drive/folders/1FVGLeF8UthA2NsTczZ1Tv6CyjEUVCWxm?usp=sharing)

## README – HƯỚNG DẪN CÀI ĐẶT VÀ CHẠY AUTOMATION TESTING PROJECT - GROUP16

## 1. Tổng quan dự án

Nhóm 16 tự động hóa kiểm thử giao diện và các luồng mua sắm trên [Kicap.vn](https://kicap.vn/), từ tìm sản phẩm và chọn phiên bản đến giỏ hàng, thanh toán và quản lý sổ địa chỉ.

## 2. Thành viên và phân công

| Thành viên | Chức năng phụ trách | Test Suite |
| --- | --- | --- |
| Hoàng Minh Tuấn – 21130600 | Chi tiết sản phẩm, Phiên bản sản phẩm, Thanh toán | `ASM8TestSuite` (75 ca) |
| Nguyễn Trần Thanh Phong | Giỏ hàng, Tìm kiếm và Lọc, Sổ địa chỉ | `PhongTestSuite` (90 ca) |

## 3. Công nghệ và cấu trúc thư mục

**Công cụ:** Java 17, Selenium WebDriver, JUnit 4, Maven (Surefire), IntelliJ IDEA và Google Chrome.

```text
Kiem_Thu_Nhom16/
├── README.md
└── Automation Testing Project - Group 16/
    ├── pom.xml
    ├── kicap-test.properties
    ├── src/test/java/                # Test scripts và hai class Test Suite
    ├── screenshots/                  # Ảnh minh chứng do test lưu
    └── target/surefire-reports/      # Báo cáo được Maven tạo sau khi chạy
```

## 4. Cài đặt và cấu hình

1. Cài **JDK 17** và **Google Chrome**. Dùng **IntelliJ IDEA** để chạy từ IDE hoặc cài **Maven** để chạy từ Terminal. Kiểm tra `java -version` và `mvn -version` nếu dùng Terminal.
2. Trong IntelliJ, mở thư mục chứa `pom.xml`, chọn **Project SDK: JDK 17**, rồi **Maven → Reload All Maven Projects**. Trong **Run → Edit Configurations**, chọn **JRE: Java 17** và đặt **Working directory** là thư mục chứa `pom.xml`.
3. Kiểm tra URL sản phẩm trong `kicap-test.properties`. Giữ cấu hình sau khi test trên website thật: Có thể xóa đi email và mật khẩu để đăng nhập tài khoản của mình

## 5. Chạy test riêng và chạy cả nhóm

**IntelliJ:** Trong `src/test/java/`, nhấn chuột phải vào `HoangMinhTuan_TestSuite.java` (Tuấn) hoặc `PhongTestSuite.java` (Phong) và chọn **Run**. Muốn chạy một chức năng hoặc một test case, mở class tương ứng rồi chọn **Run** cạnh tên class hoặc phương thức test.

**Maven:** Từ thư mục gốc repo, mở Terminal và chạy:

```bash
cd "Automation Testing Project - Group 16"

# Suite của Tuấn
mvn -Dtest=HoangMinhTuan_TestSuite test

# Suite của Phong
mvn -Dtest=PhongTestSuite test

# Chạy toàn bộ hai suite của nhóm trong một lần
mvn "-Dtest=HoangMinhTuan_TestSuite,PhongTestSuite" test
```

Ví dụ chạy riêng một chức năng: `mvn -Dtest=HoangMinhTuan_Payment test` (Thanh toán của Tuấn) hoặc `mvn -Dtest=ShoppingCartTest test` (Giỏ hàng của Phong).

## 6. Xem Test Reports và Screenshots

- **Kết quả chạy:** xem cửa sổ **Run** trong IntelliJ hoặc các tệp `.txt` và `.xml` trong `target/surefire-reports/` sau khi chạy Maven.
- **Ảnh minh chứng:** mở `screenshots/` trong thư mục chạy test. Tên ảnh có dạng `<TênClass>_<TênPhươngThức>.png`.
- **Báo cáo tổng hợp:** mở tab **TestReport** trong [TestReport-EvidenceURL](https://drive.google.com/drive/folders/1H2NZDa5tvbheIC1l4KVSKXER-dcE3nN6?usp=drive_link). Lượt tham chiếu của Tuấn ngày **28/11/2026**: **37 Pass, 13 Fail, 25 Skipped** trên 75 ca. Lượt tham chiếu của Phong ngày **29/11/2026**: **67 Pass, 15 Fail, 8 Skipped** trên 90 ca. 


