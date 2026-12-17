package io.github.tuantha8203.service;

import io.github.tuantha8203.model.CartItem;
import io.github.tuantha8203.model.Coupon;
import io.github.tuantha8203.model.Product;
import io.github.tuantha8203.repository.CartRepository;
import io.github.tuantha8203.repository.CouponRepository;
import io.github.tuantha8203.repository.OrderRepository;
import io.github.tuantha8203.repository.ProductRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class CartServicePricingTest {

    static final LocalDate TODAY = LocalDate.of(2026, 6, 15);
    static final LocalDate NEXT_YEAR = TODAY.plusYears(1);

    // ===== Repository giả: kế thừa class JDBC thật, truyền null cho Database =====

    static class FakeCartRepository extends CartRepository {
        final List<CartItem> items = new ArrayList<>();

        FakeCartRepository() {
            super(null);
        }

        @Override
        public List<CartItem> findByCustomer(String customer) {
            List<CartItem> result = new ArrayList<>();
            for (CartItem item : items) {
                if (item.getCustomer().equals(customer)) {
                    result.add(item);
                }
            }
            return result;
        }

        // CR10: showCart giờ hỏi phương thức giao; class giả phải trả lời,
        // nếu không sẽ chạy hàm thật với database = null
        @Override
        public String findShippingMethod(String customer) {
            return "STANDARD";
        }
    }

    static class FakeProductRepository extends ProductRepository {
        final Map<String, Product> products = new HashMap<>();

        FakeProductRepository() {
            super(null);
        }

        @Override
        public Product findBySku(String sku) {
            return products.get(sku);
        }
    }

    static class FakeCouponRepository extends CouponRepository {
        final Map<String, Coupon> coupons = new HashMap<>();

        FakeCouponRepository() {
            super(null);
        }

        @Override
        public Coupon findByCode(String code) {
            return coupons.get(code);
        }
    }

    static class FakeOrderRepository extends OrderRepository {
        FakeOrderRepository() {
            super(null);
        }

        // chưa có đơn nào: mã nào cũng chưa dùng, còn lượt
        @Override
        public int countByCustomerAndCoupon(String customer, String couponCode) {
            return 0;
        }

        @Override
        public int countByCoupon(String couponCode) {
            return 0;
        }
    }

    // ===== CartService với "hôm nay" cố định =====

    static class CartServiceAtFixedDate extends CartService {
        CartServiceAtFixedDate(CartRepository cart, ProductRepository product, CouponRepository coupon, OrderRepository order) {
            super(cart, product, coupon, order);
        }

        @Override
        protected LocalDate today() {
            return TODAY;
        }
    }

    // ===== Chuẩn bị =====

    FakeCartRepository cartRepository;
    FakeCouponRepository couponRepository;
    CartService service;

    @BeforeEach
    void setUp() {
        cartRepository = new FakeCartRepository();
        FakeProductRepository productRepository = new FakeProductRepository();
        couponRepository = new FakeCouponRepository();
        FakeOrderRepository orderRepository = new FakeOrderRepository();

        productRepository.products.put("SKU1", new Product("SKU1", "Ao-thun", 150000, 10));
        productRepository.products.put("SKU2", new Product("SKU2", "Quan-jean", 400000, 5));

        service = new CartServiceAtFixedDate(cartRepository, productRepository, couponRepository, orderRepository);
    }

    private void cart(String sku, int quantity) {
        cartRepository.items.add(new CartItem("alice", sku, quantity));
    }

    private void coupon(String code, String type, long value, long maxDiscount, LocalDate expiresOn, long minOrder) {
        couponRepository.coupons.put(code, new Coupon(code, type, value, maxDiscount, expiresOn, minOrder, 100));
    }

    // trả về {subtotal, discount, shipping, total}
    private long[] show(String... couponCodes) {
        return service.showCart("alice", couponCodes);
    }

    private void assertError(String expectedCode, String... couponCodes) {
        RuntimeException e = assertThrows(RuntimeException.class, () -> show(couponCodes));
        assertEquals(expectedCode, e.getMessage());
    }

    // ===== 9 trường hợp =====

    @Test
    void noCoupon() {
        cart("SKU1", 2);
        assertArrayEquals(new long[]{300000, 0, 30000, 330000}, show());
    }

    @Test
    void percentCoupon() {
        cart("SKU1", 2);
        coupon("SALE10", "PERCENT", 10, 50000, NEXT_YEAR, 0);
        assertArrayEquals(new long[]{300000, 30000, 30000, 300000}, show("SALE10"));
    }

    @Test
    void percentCouponCapped() {
        cart("SKU1", 2);
        coupon("BIG20", "PERCENT", 20, 50000, NEXT_YEAR, 0);
        assertArrayEquals(new long[]{300000, 50000, 30000, 280000}, show("BIG20"));
    }

    @Test
    void fixedCouponLargerThanSubtotal() {
        cart("SKU1", 2);
        coupon("GIAM500K", "FIXED", 500000, 0, NEXT_YEAR, 0);
        assertArrayEquals(new long[]{300000, 300000, 30000, 30000}, show("GIAM500K"));
    }

    @Test
    void buy2Get1() {
        cart("SKU1", 7);
        coupon("B2G1", "BUY2GET1", 0, 0, NEXT_YEAR, 0);
        assertArrayEquals(new long[]{1050000, 300000, 30000, 780000}, show("B2G1"));
    }

    @Test
    void freeShip() {
        cart("SKU1", 2);
        coupon("SHIP0", "FREESHIP", 0, 0, NEXT_YEAR, 0);
        assertArrayEquals(new long[]{300000, 0, 0, 300000}, show("SHIP0"));
    }

    @Test
    void shipMinOrderCheckedAfterMoneyDiscount() {
        cart("SKU1", 2);
        coupon("SALE10", "PERCENT", 10, 50000, NEXT_YEAR, 0);
        coupon("SHIP300", "FREESHIP", 0, 0, NEXT_YEAR, 300000);
        assertError("COUPON_MIN_ORDER_NOT_MET", "SALE10", "SHIP300");
    }

    @Test
    void couponExpiredYesterday() {
        cart("SKU1", 2);
        coupon("OLD10", "PERCENT", 10, 0, TODAY.minusDays(1), 0);
        assertError("COUPON_EXPIRED", "OLD10");
    }

    @Test
    void couponExpiringTodayIsValid() {
        cart("SKU1", 2);
        coupon("TODAY10", "PERCENT", 10, 0, TODAY, 0);
        assertArrayEquals(new long[]{300000, 30000, 30000, 300000}, show("TODAY10"));
    }
}