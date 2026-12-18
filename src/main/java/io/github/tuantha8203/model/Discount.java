package io.github.tuantha8203.model;

// Cách giảm giá của một loại mã. Thêm loại mã mới là thêm một class, rồi đăng ký trong DiscountFactory
public interface Discount {

    // before: giá khi chưa áp mã. Trả về giá sau khi áp mã
    PriceBreakdown apply(PriceBreakdown before, PricingInput input);

    // Mỗi đơn chỉ được dùng tối đa một mã của mỗi nhóm, xem CouponCombination
    CouponGroup group();
}
