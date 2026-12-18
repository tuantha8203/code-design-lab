package io.github.tuantha8203.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

// Luật của từng cách giao (CR10)
class ShippingMethodTest {

    // Tổng số lượng 3
    private static final List<OrderLine> LINES = List.of(
            new OrderLine("SKU1", new Quantity(2), new Money(150000)),
            new OrderLine("SKU2", new Quantity(1), new Money(400000)));

    private static void assertFees(long fee, long withFreeShip, ShippingMethod method) {
        assertEquals(new Money(fee), method.fee(LINES));
        assertEquals(new Money(withFreeShip), method.feeWithFreeShip(method.fee(LINES)));
    }

    @Test
    @DisplayName("STANDARD: phí cố định, FREESHIP miễn hết")
    void standard() {
        assertFees(30000, 0, new StandardShipping());
    }

    @Test
    @DisplayName("EXPRESS: tính theo tổng số lượng, FREESHIP chỉ giảm 30.000")
    void express() {
        assertFees(55000, 25000, new ExpressShipping());
    }

    @Test
    @DisplayName("PICKUP: miễn phí, không dùng được FREESHIP")
    void pickup() {
        assertEquals(new Money(0), new StorePickup().fee(LINES));
        ShopException error = assertThrows(ShopException.class, () -> new StorePickup().feeWithFreeShip(new Money(0)));
        assertEquals(ErrorCode.COUPON_NOT_APPLICABLE, error.code());
    }

    @Test
    @DisplayName("Tìm theo tên, tên lạ thì báo lỗi")
    void byName() {
        for (ShippingMethod method : List.of(new StandardShipping(), new ExpressShipping(), new StorePickup())) {
            assertEquals(method, ShippingMethods.byName(method.name()));
        }
        assertThrows(IllegalArgumentException.class, () -> ShippingMethods.byName("ROCKET"));
    }
}
