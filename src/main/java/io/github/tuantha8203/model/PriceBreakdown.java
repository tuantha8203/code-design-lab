package io.github.tuantha8203.model;

// Bảng giá của giỏ hàng: tạm tính, tiền giảm, phí ship. Tổng luôn được tính ra nên không thể lệch
public record PriceBreakdown(Money subtotal, Money discount, Money shipping) {

    public Money total() {
        return subtotal.minus(discount).plus(shipping);
    }
}
