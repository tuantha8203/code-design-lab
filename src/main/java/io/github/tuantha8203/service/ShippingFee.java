package io.github.tuantha8203.service;

// CR10: luật phí ship và luật FREESHIP theo phương thức giao, dùng chung cho cart show và checkout
public final class ShippingFee {

    private ShippingFee() {
    }

    public static boolean isKnown(String method) {
        return method.equals("STANDARD") || method.equals("EXPRESS") || method.equals("PICKUP");
    }

    public static long fee(String method, int totalQuantity) {
        if (method.equals("EXPRESS")) {
            return 40000 + 5000L * totalQuantity;
        }
        if (method.equals("PICKUP")) {
            return 0;
        }
        // STANDARD
        return 30000;
    }

    // phí ship sau khi áp mã FREESHIP
    public static long applyFreeship(String method, long fee) {
        if (method.equals("PICKUP")) {
            // nhận tại cửa hàng thì phí đã là 0, không có gì để miễn
            throw new RuntimeException("COUPON_NOT_APPLICABLE");
        }
        if (method.equals("EXPRESS")) {
            // giảm đúng bằng phí STANDARD, khách trả phần chênh
            return Math.max(0, fee - 30000);
        }
        // STANDARD
        return 0;
    }
}