package io.github.tuantha8203.model;

import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

// Các mã dùng chung cho một đơn: không mã, một mã, hoặc nhiều mã khác nhóm.
// Tự xếp theo thứ tự áp dụng, không phụ thuộc thứ tự khách nhập
public record CouponCombination(List<CouponFacts> coupons) {

    public CouponCombination {
        Set<CouponGroup> groups = new HashSet<>();
        for (CouponFacts facts : coupons) {
            if (!groups.add(groupOf(facts))) {
                throw new ShopException(ErrorCode.COUPON_COMBINATION_NOT_ALLOWED);
            }
        }
        coupons = coupons.stream().sorted(Comparator.comparing(CouponCombination::groupOf)).toList();
    }

    private static CouponGroup groupOf(CouponFacts facts) {
        return facts.coupon().getDiscount().group();
    }
}
