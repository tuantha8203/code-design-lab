package io.github.tuantha8203.controller;

import io.github.tuantha8203.model.CouponCode;
import io.github.tuantha8203.model.ErrorCode;
import io.github.tuantha8203.model.ShopException;
import io.github.tuantha8203.service.CouponService;

import java.time.LocalDate;

public class CouponCommands implements CommandGroup {

    private final CouponService couponService;

    public CouponCommands(CouponService couponService) {
        this.couponService = couponService;
    }

    @Override
    public String run(String[] parts) {
        if (parts[1].equals("add")) {
            String code = parts[2];
            String type = parts[3];
            long value = Long.parseLong(parts[4]);
            long maxDiscount = Long.parseLong(parts[5]);
            LocalDate expiresOn = LocalDate.parse(parts[6]);
            long minOrder = Long.parseLong(parts[7]);
            int maxUses = Integer.parseInt(parts[8]);
            try {
                couponService.addCoupon(new CouponCode(code), type, value, maxDiscount, expiresOn, minOrder, maxUses);
            } catch (IllegalArgumentException e) {
                throw new ShopException(ErrorCode.INVALID_COUPON);
            }
            return "OK coupon " + code;
        }
        return UNKNOWN_COMMAND;
    }
}
