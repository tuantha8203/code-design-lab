package io.github.tuantha8203.repository;

import io.github.tuantha8203.model.Money;
import io.github.tuantha8203.model.Product;

import java.util.List;
import java.util.Map;
import java.util.Optional;

public interface ProductRepository {

    void insert(Product product);

    Optional<Product> findBySku(String sku);

    void reduceStock(String sku, int quantity);

    void increaseStock(String sku, int quantity);

    void updateMaxPerOrder(String sku, int maxPerOrder);

    // Đổi giá cả lô: hoặc đổi hết, hoặc không đổi sản phẩm nào
    void updatePrices(Map<String, Money> prices);

    // Xếp theo SKU
    List<String> findAllSkus();
}
