package io.github.tuantha8203.model;

import java.util.List;

// Giao nhanh: phí tăng theo số lượng. FREESHIP chỉ giảm bằng phí giao thường, khách trả phần chênh
public record ExpressShipping() implements ShippingMethod {

    private static final Money BASE_FEE = new Money(40000);
    private static final Money FEE_PER_ITEM = new Money(5000);

    @Override
    public String name() {
        return "EXPRESS";
    }

    @Override
    public Money fee(List<OrderLine> lines) {
        Money fee = BASE_FEE;
        for (OrderLine line : lines) {
            fee = fee.plus(FEE_PER_ITEM.times(line.quantity().value()));
        }
        return fee;
    }

    @Override
    public Money feeWithFreeShip(Money fee) {
        return fee.minus(StandardShipping.FEE);
    }
}
