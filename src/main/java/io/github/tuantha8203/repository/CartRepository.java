package io.github.tuantha8203.repository;

import io.github.tuantha8203.model.CartItem;
import io.github.tuantha8203.model.Quantity;
import io.github.tuantha8203.model.ShippingMethod;

import java.util.List;

public interface CartRepository {

    // Tìm số lượng của 1 sản phẩm trong giỏ hàng của 1 customer
    // Trả về int chứ không phải Quantity, vì 0 nghĩa là chưa có trong giỏ
    int findQuantity(String customer, String sku);

    // Danh sách các sản phẩm của 1 customer, hay nói rõ hơn là giỏ hàng của 1 customer
    List<CartItem> findByCustomer(String customer);

    // Xóa 1 sản phẩm trong giỏ hàng của customer
    void delete(String customer, String sku);

    // Khách chưa chọn thì trả về cách giao mặc định
    ShippingMethod findShippingMethod(String customer);

    void setShippingMethod(String customer, ShippingMethod method);

    // Đưa giỏ về như mới sau khi đặt hàng: xóa hết sản phẩm và cách giao đã chọn
    void clear(String customer);

    // Thêm sản phẩm vào giỏ hàng của customer
    void addQuantity(String customer, String sku, Quantity quantity);
}
