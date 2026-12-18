package io.github.tuantha8203.service.checkout;

import io.github.tuantha8203.model.ErrorCode;
import io.github.tuantha8203.model.Money;
import io.github.tuantha8203.model.ShopException;

import java.util.function.ToIntFunction;

// Khách chưa có đơn nào thì tổng tiền không được vượt mức này
public class FirstOrderLimitRule implements CheckoutRule<PricedCheckout> {

    private static final Money LIMIT = new Money(3000000);

    private final ToIntFunction<String> orderCountOf;

    // orderCountOf: tên khách → số đơn khách đã đặt
    public FirstOrderLimitRule(ToIntFunction<String> orderCountOf) {
        this.orderCountOf = orderCountOf;
    }

    @Override
    public void check(PricedCheckout request) {
        if (LIMIT.isLessThan(request.total()) && orderCountOf.applyAsInt(request.customer()) == 0) {
            throw new ShopException(ErrorCode.FIRST_ORDER_LIMIT);
        }
    }
}
