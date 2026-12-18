package io.github.tuantha8203.service.checkout;

import io.github.tuantha8203.model.ErrorCode;
import io.github.tuantha8203.model.ShopException;
import io.github.tuantha8203.service.ShopStatus;

public class ShopOpenRule implements CheckoutRule<CheckoutRequest> {

    private final ShopStatus shopStatus;

    public ShopOpenRule(ShopStatus shopStatus) {
        this.shopStatus = shopStatus;
    }

    @Override
    public void check(CheckoutRequest request) {
        if (shopStatus.isMaintenance()) {
            throw new ShopException(ErrorCode.SHOP_CLOSED);
        }
    }
}
