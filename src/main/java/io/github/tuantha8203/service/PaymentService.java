package io.github.tuantha8203.service;

import io.github.tuantha8203.model.ErrorCode;
import io.github.tuantha8203.model.Money;
import io.github.tuantha8203.model.ShopException;

import java.util.List;
import java.util.UUID;

// Giữ các cổng thanh toán và cổng đang chọn. Không biết cổng nào là của ai
public class PaymentService {

    private final List<PaymentGateway> gateways;
    private PaymentGateway selected;

    // Cổng đầu tiên là cổng mặc định
    public PaymentService(List<PaymentGateway> gateways) {
        this.gateways = List.copyOf(gateways);
        this.selected = this.gateways.getFirst();
    }

    public void selectGateway(String name) {
        selected = gateways.stream()
                .filter(gateway -> gateway.name().equals(name))
                .findFirst()
                .orElseThrow(() -> new ShopException(ErrorCode.PAYMENT_GATEWAY_NOT_FOUND));
    }

    // trả về true nếu thanh toán thành công
    public boolean pay(Money amount) {
        // Luật của shop, đúng với mọi cổng: đơn 0đ thì không có gì để trừ
        if (amount.equals(new Money(0))) {
            return true;
        }
        return selected.charge("PAY-" + UUID.randomUUID(), amount) == PaymentResult.OK;
    }
}
