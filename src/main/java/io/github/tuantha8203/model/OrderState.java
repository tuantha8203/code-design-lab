package io.github.tuantha8203.model;

/*
 * Trạng thái của một đơn hàng. Mỗi trạng thái tự biết được làm gì và sẽ chuyển sang đâu.
 * Mặc định là từ chối: trạng thái nào cho phép việc gì thì tự ghi đè việc đó.
 * Ở đây chỉ có luật. Hoàn tiền, cộng kho, gửi email là việc của OrderService.
 */
public interface OrderState {

    String name();

    default OrderState ship() {
        throw new ShopException(ErrorCode.INVALID_STATUS);
    }

    default OrderState complete() {
        throw new ShopException(ErrorCode.INVALID_STATUS);
    }

    default OrderState cancel() {
        throw new ShopException(ErrorCode.INVALID_STATUS);
    }
}
