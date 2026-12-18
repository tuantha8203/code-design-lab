package io.github.tuantha8203.service;

import io.github.tuantha8203.model.Money;

// Một cổng thanh toán, viết theo thứ checkout cần chứ không theo API của bên nào
public interface PaymentGateway {

    String name();

    // paymentRef: mã tham chiếu của lần thanh toán này, mỗi lần một mã khác nhau. amount luôn lớn hơn 0.
    // Trả về true nếu đã trừ tiền, false nếu bị từ chối
    boolean charge(String paymentRef, Money amount);
}
