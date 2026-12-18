package io.github.tuantha8203.model;

import java.time.LocalDate;

public class Coupon {
    private final CouponCode code; // mã giảm giá
    private final String type; // Tên loại mã, xem DiscountFactory
    private final long value; // Giá trị dựa trên type, nếu type = PERCENT thì value từ 0 - 100, type = FIXED thì value chính là số tiền giảm, các loại khác ghi 0
    private final Money maxDiscount; // Giá trị giảm tối đa, chỉ dành cho type = PERCENT. Ví dụ tôi muốn giảm tối đa 100.000 VND
    private final LocalDate expiresOn; // Thời gian của mã giảm giá, hết thời hạn không thể sử dụng
    private final Money minOrder; // Giá trị của đơn hàng phải đạt mức tối thiểu là bao nhiêu thì mới được sử dụng mã giảm giá
    private final int maxUses; // Số lượng mã giảm giá, ví dụ có 100 mã, thì chỉ có 100 đơn hàng được sử dụng. Mỗi đơn hàng chỉ được apply mã này 1 lần
    private final Discount discount; // Cách giảm giá, suy ra từ type, value và maxDiscount

    public Coupon(CouponCode code, String type, long value, Money maxDiscount, LocalDate expiresOn, Money minOrder, int maxUses) {
        if (value < 0) {
            throw new IllegalArgumentException("Giá trị mã giảm giá không được âm: " + value);
        }
        if (maxUses < 0) {
            throw new IllegalArgumentException("Số lượt dùng không được âm: " + maxUses);
        }
        this.code = code;
        this.type = type;
        this.value = value;
        this.maxDiscount = maxDiscount;
        this.expiresOn = expiresOn;
        this.minOrder = minOrder;
        this.maxUses = maxUses;
        this.discount = DiscountFactory.create(type, value, maxDiscount);
    }

    public CouponCode getCode() {
        return code;
    }

    public String getType() {
        return type;
    }

    public long getValue() {
        return value;
    }

    public Money getMaxDiscount() {
        return maxDiscount;
    }

    public Discount getDiscount() {
        return discount;
    }

    public LocalDate getExpiresOn() {
        return expiresOn;
    }

    public Money getMinOrder() {
        return minOrder;
    }

    public int getMaxUses() {
        return maxUses;
    }
}
