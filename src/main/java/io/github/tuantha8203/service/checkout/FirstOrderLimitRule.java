package io.github.tuantha8203.service.checkout;

import io.github.tuantha8203.model.ErrorCode;
import io.github.tuantha8203.model.Money;
import io.github.tuantha8203.model.ShopException;
import io.github.tuantha8203.repository.OrderHistory;

// Khách chưa có đơn nào thì tổng tiền không được vượt mức này
public class FirstOrderLimitRule implements CheckoutRule<PricedCheckout> {

    private static final Money LIMIT = new Money(3000000);

    private final OrderHistory orderHistory;

    public FirstOrderLimitRule(OrderHistory orderHistory) {
        this.orderHistory = orderHistory;
    }

    @Override
    public void check(PricedCheckout request) {
        if (LIMIT.isLessThan(request.total()) && orderHistory.countByCustomer(request.customer()) == 0) {
            throw new ShopException(ErrorCode.FIRST_ORDER_LIMIT);
        }
    }
}
