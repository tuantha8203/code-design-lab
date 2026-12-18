package io.github.tuantha8203.service.checkout;

import java.util.List;

// Hai chuỗi kiểm tra, trước và sau khi tính giá. Chạy theo thứ tự trong danh sách, dừng ở luật đầu tiên không cho qua
public record CheckoutRules(List<CheckoutRule<CheckoutRequest>> beforePricing, List<CheckoutRule<PricedCheckout>> afterPricing) {

    public void check(CheckoutRequest request) {
        beforePricing.forEach(rule -> rule.check(request));
    }

    public void check(PricedCheckout request) {
        afterPricing.forEach(rule -> rule.check(request));
    }
}
