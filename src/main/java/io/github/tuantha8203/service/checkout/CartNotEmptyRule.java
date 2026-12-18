package io.github.tuantha8203.service.checkout;

import io.github.tuantha8203.model.ErrorCode;
import io.github.tuantha8203.model.ShopException;

public class CartNotEmptyRule implements CheckoutRule<CheckoutRequest> {

    @Override
    public void check(CheckoutRequest request) {
        if (request.items().isEmpty()) {
            throw new ShopException(ErrorCode.CART_EMPTY);
        }
    }
}
