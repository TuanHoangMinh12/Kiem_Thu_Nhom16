import org.junit.runner.RunWith;
import org.junit.runners.Suite;

/*
 * Test Suite chạy toàn bộ bài ASM8 theo thứ tự:
 * 1. Chi tiết sản phẩm
 * 2. Phiên bản sản phẩm
 * 3. Thanh toán
 */
@RunWith(Suite.class)
@Suite.SuiteClasses({
        HoangMinhTuan_ProductDetails.class,
        HoangMinhTuan_ProductVersion.class,
        HoangMinhTuan_Payment.class
})
public class HoangMinhTuan_TestSuite {

}