package io.github.tuantha8203.service.checkout;

import io.github.tuantha8203.model.CartItem;
import io.github.tuantha8203.model.ErrorCode;
import io.github.tuantha8203.model.Product;
import io.github.tuantha8203.model.ShopException;
import io.github.tuantha8203.repository.ProductRepository;

// Mỗi sản phẩm có thể giới hạn số lượng trong một đơn. Xét hết cả giỏ trước khi tới luật hết hàng
public class QuantityLimitRule implements CheckoutRule<CheckoutRequest> {

    private final ProductRepository productRepository;

    public QuantityLimitRule(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    @Override
    public void check(CheckoutRequest request) {
        for (CartItem item : request.items()) {
            Product product = productRepository.findBySku(item.sku())
                    .orElseThrow(() -> new ShopException(ErrorCode.PRODUCT_NOT_FOUND));
            // 0 nghĩa là không giới hạn
            if (product.getMaxPerOrder() > 0 && item.quantity().value() > product.getMaxPerOrder()) {
                throw new ShopException(ErrorCode.QUANTITY_LIMIT_EXCEEDED);
            }
        }
    }
}
