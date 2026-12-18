package io.github.tuantha8203.service;

import io.github.tuantha8203.model.ErrorCode;
import io.github.tuantha8203.model.Money;
import io.github.tuantha8203.model.ShopException;

import java.util.List;
import java.util.UUID;

// Giữ các cổng thanh toán và cổng đang chọn. Không biết cổng nào là của ai
public class PaymentService {

    private final List<PaymentGateway> gateways;
    private final List<Refundable> refundables;
    private PaymentGateway selected;

    // Cổng đầu tiên là cổng mặc định. refundables là những cổng hoàn tiền được
    public PaymentService(List<PaymentGateway> gateways, List<Refundable> refundables) {
        this.gateways = List.copyOf(gateways);
        this.refundables = List.copyOf(refundables);
        this.selected = this.gateways.getFirst();
    }

    public void selectGateway(String name) {
        selected = gateways.stream()
                .filter(gateway -> gateway.name().equals(name))
                .findFirst()
                .orElseThrow(() -> new ShopException(ErrorCode.PAYMENT_GATEWAY_NOT_FOUND));
    }

    public String selectedGateway() {
        return selected.name();
    }

    // trả về true nếu thanh toán thành công
    public boolean pay(Money amount) {
        // Luật của shop, đúng với mọi cổng: đơn 0đ thì không có gì để trừ
        if (amount.equals(new Money(0))) {
            return true;
        }
        return selected.charge("PAY-" + UUID.randomUUID(), amount) == PaymentResult.OK;
    }

    // Hoàn tiền qua cổng đã thu tiền, không phải cổng đang chọn. Không hoàn được thì ném ShopException
    public void refund(String gatewayName, String refundRef, Money amount) {
        // Đơn 0đ lúc thu không gọi cổng, nên lúc hoàn cũng không
        if (amount.equals(new Money(0))) {
            return;
        }
        Refundable refundable = refundables.stream()
                .filter(candidate -> candidate.name().equals(gatewayName))
                .findFirst()
                .orElseThrow(() -> new ShopException(ErrorCode.REFUND_NOT_SUPPORTED));
        if (refundable.refund(refundRef, amount) != PaymentResult.OK) {
            throw new ShopException(ErrorCode.REFUND_FAILED);
        }
    }
}
