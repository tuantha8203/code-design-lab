package io.github.tuantha8203.model;

import java.util.List;

// Giao thường: phí cố định, FREESHIP miễn hết
public record StandardShipping() implements ShippingMethod {

    static final Money FEE = new Money(30000);

    @Override
    public String name() {
        return "STANDARD";
    }

    @Override
    public Money fee(List<OrderLine> lines) {
        return FEE;
    }

    @Override
    public Money feeWithFreeShip(Money fee) {
        return new Money(0);
    }
}
