package io.github.tuantha8203.model;

import java.util.Set;

// Trạng thái của đơn hàng và luật chuyển trạng thái. Tên của từng giá trị cũng là chuỗi lưu trong database
public enum OrderStatus {

    PAID, SHIPPING, COMPLETED, CANCELLED;

    // Được chuyển sang đâu. Đừng viết default: nhờ vậy thêm trạng thái mà quên ở đây thì không biên dịch được
    private Set<OrderStatus> next() {
        return switch (this) {
            case PAID -> Set.of(SHIPPING, CANCELLED);
            case SHIPPING -> Set.of(COMPLETED);
            case COMPLETED, CANCELLED -> Set.of();
        };
    }

    // Trả về trạng thái mới. Không được chuyển thì ném ShopException
    public OrderStatus moveTo(OrderStatus target) {
        if (!next().contains(target)) {
            throw new ShopException(ErrorCode.INVALID_STATUS);
        }
        return target;
    }
}
