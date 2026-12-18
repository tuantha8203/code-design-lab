package io.github.tuantha8203.controller;

import io.github.tuantha8203.model.CouponCode;
import io.github.tuantha8203.model.ErrorCode;
import io.github.tuantha8203.model.Quantity;
import io.github.tuantha8203.model.ShopException;

import java.util.List;

// Đổi dữ liệu thô khách gửi vào thành kiểu của model. Dùng chung cho mọi giao diện
final class ShopInput {

    private ShopInput() {
    }

    static Quantity quantity(int value) {
        try {
            return new Quantity(value);
        } catch (IllegalArgumentException e) {
            throw new ShopException(ErrorCode.INVALID_QUANTITY);
        }
    }

    // Có được dùng chung các mã này hay không thì CouponCombination quyết định
    static List<CouponCode> couponCodes(List<String> codes) {
        return codes.stream().map(CouponCode::new).toList();
    }
}
