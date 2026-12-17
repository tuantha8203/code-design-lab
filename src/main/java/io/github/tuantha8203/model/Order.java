package io.github.tuantha8203.model;

import java.time.LocalDate;

public class Order {
    private long id; // Mã đơn hàng
    private String customer;
    private String status; // Trạng thái của đơn hàng
    private String couponCode; // Đơn hàng có sài mã giảm giá thì đây chính là mã giảm giá
    private long subtotal; // Số tiền của đơn hàng trước khi sử dụng mã giảm giá
    private long discount; // Số tiền giảm giá nếu có sài mã giảm giá
    private long shipping; // Số tiền ship
    private long total; // total = subtotal - discount + shipping
    private LocalDate createdOn;
    private String paymentGateway; // Cổng đã thu tiền đơn này: fakepay / quickpay
    private String shippingMethod; // Phương thức giao: STANDARD / EXPRESS / PICKUP

    public Order() {
    }

    public Order(long id, String customer, String status, String couponCode, long subtotal, long discount, long shipping, long total, LocalDate createdOn, String paymentGateway, String shippingMethod) {
        this.id = id;
        this.customer = customer;
        this.status = status;
        this.couponCode = couponCode;
        this.subtotal = subtotal;
        this.discount = discount;
        this.shipping = shipping;
        this.total = total;
        this.createdOn = createdOn;
        this.paymentGateway = paymentGateway;
        this.shippingMethod = shippingMethod;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getCustomer() {
        return customer;
    }

    public void setCustomer(String customer) {
        this.customer = customer;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getCouponCode() {
        return couponCode;
    }

    public void setCouponCode(String couponCode) {
        this.couponCode = couponCode;
    }

    public long getSubtotal() {
        return subtotal;
    }

    public void setSubtotal(long subtotal) {
        this.subtotal = subtotal;
    }

    public long getDiscount() {
        return discount;
    }

    public void setDiscount(long discount) {
        this.discount = discount;
    }

    public long getShipping() {
        return shipping;
    }

    public void setShipping(long shipping) {
        this.shipping = shipping;
    }

    public long getTotal() {
        return total;
    }

    public void setTotal(long total) {
        this.total = total;
    }

    public LocalDate getCreatedOn() {
        return createdOn;
    }

    public void setCreatedOn(LocalDate createdOn) {
        this.createdOn = createdOn;
    }

    public String getPaymentGateway() {
        return paymentGateway;
    }

    public void setPaymentGateway(String paymentGateway) {
        this.paymentGateway = paymentGateway;
    }

    public String getShippingMethod() {
        return shippingMethod;
    }

    public void setShippingMethod(String shippingMethod) {
        this.shippingMethod = shippingMethod;
    }
}
