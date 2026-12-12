package io.github.tuantha8203.model;

import java.time.LocalDate;

public class Coupon {
    private String code; // mã giảm giá
    private String type; // loại giảm giá kiểu giảm bao nhiêu phần trăm hay là giảm bao nhiêu tiền PERCENT|FIXED
    private long value; // Giá trị dựa trên type, nếu type = PERCENT thì value từ 0 - 100, còn type = FIXED thì value chính là số tiền giảm
    private long maxDiscount; // Giá trị giảm tối đa, chỉ dành cho type = PERCENT. Ví dụ tôi muốn giảm tối đa 100.000 VND
    private LocalDate expiresOn; // Thời gian của mã giảm giá, hết thời hạn không thể sử dụng
    private long minOrder; // Giá trị của đơn hàng phải đạt mức tối thiểu là bao nhiêu thì mới được sử dụng mã giảm giá
    private int maxUses; // Số lượng mã giảm giá, ví dụ có 100 mã, thì chỉ có 100 đơn hàng được sử dụng. Mỗi đơn hàng chỉ được apply mã này 1 lần

    public Coupon() {
    }

    public Coupon(String code, String type, long value, long maxDiscount, LocalDate expiresOn, long minOrder, int maxUses) {
        this.code = code;
        this.type = type;
        this.value = value;
        this.maxDiscount = maxDiscount;
        this.expiresOn = expiresOn;
        this.minOrder = minOrder;
        this.maxUses = maxUses;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public long getValue() {
        return value;
    }

    public void setValue(long value) {
        this.value = value;
    }

    public long getMaxDiscount() {
        return maxDiscount;
    }

    public void setMaxDiscount(long maxDiscount) {
        this.maxDiscount = maxDiscount;
    }

    public LocalDate getExpiresOn() {
        return expiresOn;
    }

    public void setExpiresOn(LocalDate expiresOn) {
        this.expiresOn = expiresOn;
    }

    public long getMinOrder() {
        return minOrder;
    }

    public void setMinOrder(long minOrder) {
        this.minOrder = minOrder;
    }

    public int getMaxUses() {
        return maxUses;
    }

    public void setMaxUses(int maxUses) {
        this.maxUses = maxUses;
    }
}
