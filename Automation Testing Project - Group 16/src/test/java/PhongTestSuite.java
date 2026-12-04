import org.junit.runner.RunWith;
import org.junit.runners.Suite;

/** JUnit 4 suite for the Shopping Cart, Search & Filter, and Address Book workbook cases. */
@RunWith(Suite.class)
@Suite.SuiteClasses({
        Phong_ShoppingCartTest.class,
        Phong_SearchFilterTest.class,
        Phong_AddressBookTest.class
})
public class PhongTestSuite {
}
