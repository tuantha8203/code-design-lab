package io.github.tuantha8203.service.checkout;

import io.github.tuantha8203.model.ErrorCode;
import io.github.tuantha8203.model.Money;
import io.github.tuantha8203.model.ShopException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class FirstOrderLimitRuleTest {

    private static PricedCheckout totalOf(long amount) {
        return new PricedCheckout("alice", new Money(amount));
    }

    @Test
    @DisplayName("Khách mới: đúng 3 triệu thì được, hơn 1 đồng thì không")
    void newCustomerIsLimited() {
        FirstOrderLimitRule rule = new FirstOrderLimitRule(customer -> 0);

        assertDoesNotThrow(() -> rule.check(totalOf(3000000)));
        assertEquals(ErrorCode.FIRST_ORDER_LIMIT, assertThrows(ShopException.class, () -> rule.check(totalOf(3000001))).code());
    }

    @Test
    @DisplayName("Khách đã có đơn thì không bị giới hạn")
    void returningCustomerIsNotLimited() {
        assertDoesNotThrow(() -> new FirstOrderLimitRule(customer -> 1).check(totalOf(99000000)));
    }
}
