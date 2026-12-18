package io.github.tuantha8203.model;

// Mọi lỗi nghiệp vụ có thể báo cho khách. Tên của hằng số chính là mã in ra sau "ERROR "
public enum ErrorCode {
    PRODUCT_NOT_FOUND,
    OUT_OF_STOCK,
    CART_EMPTY,
    COUPON_NOT_FOUND,
    COUPON_EXPIRED,
    COUPON_MIN_ORDER_NOT_MET,
    COUPON_ALREADY_USED,
    COUPON_USAGE_LIMIT_REACHED,
    COUPON_COMBINATION_NOT_ALLOWED,
    PAYMENT_FAILED,
    ORDER_NOT_FOUND,
    INVALID_PRICE,
    INVALID_QUANTITY,
    INVALID_COUPON
}
