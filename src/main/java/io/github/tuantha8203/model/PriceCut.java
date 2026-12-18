package io.github.tuantha8203.model;

// Mức giảm giá bán của một sản phẩm, từ 1% tới 90%. Khác với mã giảm giá (Discount), thứ tính trên cả giỏ
public record PriceCut(int percent) {

    public PriceCut {
        if (percent < 1 || percent > 90) {
            throw new ShopException(ErrorCode.INVALID_PERCENT);
        }
    }

    // Làm tròn xuống. 99999 giảm 30% còn 69999
    public Money applyTo(Money price) {
        return price.percent(100 - percent);
    }
}
