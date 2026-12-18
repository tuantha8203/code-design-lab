package io.github.tuantha8203.service.checkout;

// Một bước kiểm tra trước khi trừ tiền. T là những gì đã biết ở thời điểm kiểm tra
public interface CheckoutRule<T> {

    // Không cho qua thì ném ShopException
    void check(T request);
}
