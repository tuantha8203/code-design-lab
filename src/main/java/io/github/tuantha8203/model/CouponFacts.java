package io.github.tuantha8203.model;

// Mọi thứ cần biết về mã để quyết định khách có được dùng không, và giảm bao nhiêu
public record CouponFacts(Coupon coupon, int usedByCustomer, int totalUses) {
}
