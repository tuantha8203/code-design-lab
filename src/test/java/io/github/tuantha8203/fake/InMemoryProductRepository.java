package io.github.tuantha8203.fake;

import io.github.tuantha8203.model.Money;
import io.github.tuantha8203.model.Product;
import io.github.tuantha8203.repository.ProductRepository;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class InMemoryProductRepository implements ProductRepository {

    private final Map<String, Product> products = new HashMap<>();

    @Override
    public void insert(Product product) {
        products.put(product.getSku(), product);
    }

    @Override
    public Optional<Product> findBySku(String sku) {
        return Optional.ofNullable(products.get(sku));
    }

    @Override
    public void reduceStock(String sku, int quantity) {
        Product old = products.get(sku);
        products.put(sku, new Product(sku, old.getName(), old.getPrice(), old.getStock() - quantity, old.getMaxPerOrder()));
    }

    @Override
    public void increaseStock(String sku, int quantity) {
        reduceStock(sku, -quantity);
    }

    @Override
    public void updateMaxPerOrder(String sku, int maxPerOrder) {
        Product old = products.get(sku);
        products.put(sku, new Product(sku, old.getName(), old.getPrice(), old.getStock(), maxPerOrder));
    }

    @Override
    public void updatePrices(Map<String, Money> prices) {
        prices.forEach((sku, price) -> {
            Product old = products.get(sku);
            products.put(sku, new Product(sku, old.getName(), price, old.getStock(), old.getMaxPerOrder()));
        });
    }

    @Override
    public List<String> findAllSkus() {
        return products.keySet().stream().sorted().toList();
    }
}
