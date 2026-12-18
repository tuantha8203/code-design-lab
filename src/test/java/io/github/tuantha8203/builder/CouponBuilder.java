package io.github.tuantha8203.builder;

import io.github.tuantha8203.model.Coupon;
import io.github.tuantha8203.model.CouponCode;
import io.github.tuantha8203.model.Money;

import java.time.LocalDate;

// Mặc định: SALE10, giảm 10%, không trần, còn hạn, không cần đơn tối thiểu, 100 lượt.
// Test nào phụ thuộc vào giá trị nào thì phải nêu giá trị đó ra
public class CouponBuilder {

    private CouponCode code = new CouponCode("SALE10");
    private String type = "PERCENT";
    private long value = 10;
    private Money maxDiscount = new Money(0);
    private LocalDate expiresOn = LocalDate.of(2099, 12, 31);
    private Money minOrder = new Money(0);
    private int maxUses = 100;

    public static CouponBuilder aCoupon() {
        return new CouponBuilder();
    }

    public CouponBuilder code(String code) {
        this.code = new CouponCode(code);
        return this;
    }

    public CouponBuilder freeShip() {
        this.type = "FREESHIP";
        this.value = 0;
        return this;
    }

    public CouponBuilder percent(long percent) {
        this.type = "PERCENT";
        this.value = percent;
        return this;
    }

    public CouponBuilder fixed(long amount) {
        this.type = "FIXED";
        this.value = amount;
        return this;
    }

    public CouponBuilder maxDiscount(long amount) {
        this.maxDiscount = new Money(amount);
        return this;
    }

    public CouponBuilder expiringOn(LocalDate date) {
        this.expiresOn = date;
        return this;
    }

    public CouponBuilder minOrder(long amount) {
        this.minOrder = new Money(amount);
        return this;
    }

    public CouponBuilder maxUses(int maxUses) {
        this.maxUses = maxUses;
        return this;
    }

    // Đi qua constructor thật, nên mã sai vẫn bị từ chối
    public Coupon build() {
        return new Coupon(code, type, value, maxDiscount, expiresOn, minOrder, maxUses);
    }
}
