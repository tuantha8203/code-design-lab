package io.github.tuantha8203.model;

import java.util.List;

// Nơi duy nhất liệt kê các cách giao hàng. Thêm cách mới là thêm một class và một phần tử ở đây
public final class ShippingMethods {

    // Dùng khi khách chưa chọn
    public static final ShippingMethod DEFAULT = new StandardShipping();

    private static final List<ShippingMethod> ALL = List.of(DEFAULT, new ExpressShipping(), new StorePickup());

    private ShippingMethods() {
    }

    public static ShippingMethod byName(String name) {
        return ALL.stream()
                .filter(method -> method.name().equals(name))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Cách giao hàng không tồn tại: " + name));
    }
}
