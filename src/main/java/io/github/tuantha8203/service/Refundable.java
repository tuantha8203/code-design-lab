package io.github.tuantha8203.service;

import io.github.tuantha8203.model.Money;

/*
 * Cổng hoàn tiền được. Tách khỏi PaymentGateway vì không phải cổng nào cũng làm được, ví dụ QuickPay.
 * Mọi bản cài đặt phải qua được RefundableContract.
 *
 * Người gọi phải giữ: amount lớn hơn 0; refundRef là mã của một lần hoàn tiền, chỉ dùng lại để thử lại đúng lần đó.
 * Cổng phải giữ: OK chỉ khi chắc chắn đã hoàn; bị từ chối là DECLINED, lỗi tạm thời là DOWN, không ném lỗi.
 */
public interface Refundable {

    // Trùng với tên của cổng đã thu tiền
    String name();

    PaymentResult refund(String refundRef, Money amount);
}
