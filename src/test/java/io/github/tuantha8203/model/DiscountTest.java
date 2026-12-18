package io.github.tuantha8203.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

// Test riêng từng loại mã (S2). PERCENT và FIXED đã có nhiều ca hơn trong PriceCalculatorTest
class DiscountTest {

    private static OrderLine line(String sku, int quantity, long price) {
        return new OrderLine(sku, new Quantity(quantity), new Money(price));
    }

    private static PricingInput input(List<OrderLine> lines) {
        return new PricingInput(lines, new StandardShipping());
    }

    private static PriceBreakdown price(long subtotal, long discount, long shipping) {
        return new PriceBreakdown(new Money(subtotal), new Money(discount), new Money(shipping));
    }

    @Test
    @DisplayName("PERCENT quá 100 không tạo được")
    void percentOver100IsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new PercentDiscount(101, new Money(0)));
    }

    @Test
    @DisplayName("PERCENT và FIXED không đụng tới phí ship")
    void moneyDiscountsKeepShipping() {
        PriceBreakdown before = price(300000, 0, 30000);
        assertEquals(price(300000, 30000, 30000), new PercentDiscount(10, new Money(0)).apply(before, input(List.of())));
        assertEquals(price(300000, 50000, 30000), new FixedDiscount(new Money(50000)).apply(before, input(List.of())));
    }

    @Test
    @DisplayName("FREESHIP chỉ đổi phí ship")
    void freeShippingOnlyChangesShipping() {
        assertEquals(price(300000, 0, 0), new FreeShippingDiscount().apply(price(300000, 0, 30000), input(List.of())));
    }

    @Test
    @DisplayName("BUY2GET1 tính riêng từng sản phẩm")
    void buyTwoGetOneCountsEachProduct() {
        List<OrderLine> lines = List.of(line("SKU1", 7, 150000), line("SKU2", 2, 400000), line("SKU3", 3, 10000));
        // SKU1 được 2 cái, SKU2 không đủ 3, SKU3 được 1 cái
        assertEquals(price(1880000, 310000, 30000), new BuyTwoGetOneDiscount().apply(price(1880000, 0, 30000), input(lines)));
    }
}
