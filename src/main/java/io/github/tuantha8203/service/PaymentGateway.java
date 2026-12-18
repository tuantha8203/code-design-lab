package io.github.tuantha8203.service;

import io.github.tuantha8203.model.Money;

/*
 * Một cổng thanh toán, viết theo thứ checkout cần chứ không theo API của bên nào.
 * Mọi cổng phải qua được PaymentGatewayContract.
 *
 * Người gọi phải giữ:
 * - amount tính bằng đồng và lớn hơn 0.
 * - paymentRef không rỗng, mỗi lần gọi một mã khác nhau. Gọi lại cùng mã thì có thể bị trừ tiền hai lần.
 *
 * Cổng phải giữ:
 * - Trả về true chỉ khi chắc chắn đã trừ tiền.
 * - Bị từ chối thì trả về false, không ném lỗi.
 */
public interface PaymentGateway {

    // Không rỗng và không đổi
    String name();

    boolean charge(String paymentRef, Money amount);
}
