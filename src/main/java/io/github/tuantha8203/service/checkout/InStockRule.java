package io.github.tuantha8203.service.checkout;

import io.github.tuantha8203.model.CartItem;
import io.github.tuantha8203.model.ErrorCode;
import io.github.tuantha8203.model.Product;
import io.github.tuantha8203.model.ShopException;
import io.github.tuantha8203.repository.ProductRepository;

public class InStockRule implements CheckoutRule<CheckoutRequest> {

    private final ProductRepository productRepository;

    public InStockRule(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    @Override
    public void check(CheckoutRequest request) {
        for (CartItem item : request.items()) {
            Product product = productRepository.findBySku(item.sku())
                    .orElseThrow(() -> new ShopException(ErrorCode.PRODUCT_NOT_FOUND));
            if (product.getStock() < item.quantity().value()) {
                throw new ShopException(ErrorCode.OUT_OF_STOCK);
            }
        }
    }
}
