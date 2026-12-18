package io.github.tuantha8203.model;

// Nơi duy nhất biết tên các loại mã, và đổi tên đó thành cách giảm giá
final class DiscountFactory {

    private DiscountFactory() {
    }

    static Discount create(String type, long value, Money maxDiscount) {
        return switch (type) {
            case "PERCENT" -> new PercentDiscount(value, maxDiscount);
            case "FIXED" -> new FixedDiscount(new Money(value));
            case "FREESHIP" -> new FreeShippingDiscount();
            case "BUY2GET1" -> new BuyTwoGetOneDiscount();
            default -> throw new IllegalArgumentException("Loại mã không tồn tại: " + type);
        };
    }
}
