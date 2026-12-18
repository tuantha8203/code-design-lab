package io.github.tuantha8203.service;

import io.github.tuantha8203.model.Money;

/*
 * Một cổng thanh toán, viết theo thứ checkout cần chứ không theo API của bên nào.
 * Mọi cổng phải qua được PaymentGatewayContract.
 *
 * Người gọi phải giữ:
 * - amount tính bằng đồng và lớn hơn 0.
 * - paymentRef không rỗng, và là mã của một lần thanh toán. Chỉ dùng lại mã cũ để thử lại đúng lần thanh toán đó sau khi
 *   nhận DOWN.
 *
 * Cổng phải giữ:
 * - Trả về OK chỉ khi chắc chắn đã trừ tiền.
 * - Bị từ chối thì trả về DECLINED, lỗi tạm thời thì trả về DOWN, không ném lỗi.
 * - Cùng paymentRef thì không trừ tiền hai lần. Test chung không kiểm tra được điều này: SDK QuickPay bản thử không chặn
 *   trùng mã, nên phải hỏi lại QuickPay trước khi chạy thật.
 */
public interface PaymentGateway {

    // Không rỗng và không đổi
    String name();

    PaymentResult charge(String paymentRef, Money amount);
}
