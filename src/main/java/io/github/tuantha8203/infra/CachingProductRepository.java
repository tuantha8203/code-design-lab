package io.github.tuantha8203.infra;

import io.github.tuantha8203.model.Money;
import io.github.tuantha8203.model.Product;
import io.github.tuantha8203.repository.ProductRepository;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/*
 * Bọc một ProductRepository, nhớ các sản phẩm đã đọc.
 * Chỉ đúng khi mọi thay đổi của bảng products đi qua đây. Hàm nào sửa sản phẩm thì phải quên sản phẩm đó.
 */
public class CachingProductRepository implements ProductRepository {

    private final ProductRepository inner;
    private final Map<String, Product> cache = new HashMap<>();

    public CachingProductRepository(ProductRepository inner) {
        this.inner = inner;
    }

    @Override
    public Optional<Product> findBySku(String sku) {
        Product cached = cache.get(sku);
        if (cached != null) {
            return Optional.of(cached);
        }
        // Không tìm thấy thì không nhớ, vì sản phẩm có thể được thêm sau
        Optional<Product> found = inner.findBySku(sku);
        found.ifPresent(product -> cache.put(sku, product));
        return found;
    }

    @Override
    public void insert(Product product) {
        cache.remove(product.getSku());
        inner.insert(product);
    }

    @Override
    public void reduceStock(String sku, int quantity) {
        cache.remove(sku);
        inner.reduceStock(sku, quantity);
    }

    @Override
    public void increaseStock(String sku, int quantity) {
        cache.remove(sku);
        inner.increaseStock(sku, quantity);
    }

    @Override
    public void updateMaxPerOrder(String sku, int maxPerOrder) {
        cache.remove(sku);
        inner.updateMaxPerOrder(sku, maxPerOrder);
    }

    @Override
    public void updatePrices(Map<String, Money> prices) {
        cache.keySet().removeAll(prices.keySet());
        inner.updatePrices(prices);
    }

    @Override
    public List<String> findAllSkus() {
        return inner.findAllSkus();
    }
}
