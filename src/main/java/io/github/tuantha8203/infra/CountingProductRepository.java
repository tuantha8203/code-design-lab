package io.github.tuantha8203.infra;

import io.github.tuantha8203.model.Money;
import io.github.tuantha8203.model.Product;
import io.github.tuantha8203.repository.ProductRepository;
import io.github.tuantha8203.service.ProductQueryStats;

import java.util.List;
import java.util.Map;
import java.util.Optional;

// Bọc một ProductRepository, đếm số lần đọc
public class CountingProductRepository implements ProductRepository {

    private final ProductRepository inner;
    private final ProductQueryStats stats;

    public CountingProductRepository(ProductRepository inner, ProductQueryStats stats) {
        this.inner = inner;
        this.stats = stats;
    }

    @Override
    public Optional<Product> findBySku(String sku) {
        stats.increment();
        return inner.findBySku(sku);
    }

    @Override
    public void insert(Product product) {
        inner.insert(product);
    }

    @Override
    public void reduceStock(String sku, int quantity) {
        inner.reduceStock(sku, quantity);
    }

    @Override
    public void increaseStock(String sku, int quantity) {
        inner.increaseStock(sku, quantity);
    }

    @Override
    public void updateMaxPerOrder(String sku, int maxPerOrder) {
        inner.updateMaxPerOrder(sku, maxPerOrder);
    }

    @Override
    public void updatePrices(Map<String, Money> prices) {
        inner.updatePrices(prices);
    }

    @Override
    public List<String> findAllSkus() {
        stats.increment();
        return inner.findAllSkus();
    }
}
