package io.github.tuantha8203.infra;

import io.github.tuantha8203.fake.InMemoryProductRepository;
import io.github.tuantha8203.model.Money;
import io.github.tuantha8203.model.Product;
import io.github.tuantha8203.repository.ProductRepository;
import io.github.tuantha8203.service.ProductQueryStats;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

// Cache phải bớt được lần đọc, và không bao giờ trả dữ liệu cũ (CR8)
class CachingProductRepositoryTest {

    private final ProductQueryStats stats = new ProductQueryStats();
    private final ProductRepository products = new CachingProductRepository(
            new CountingProductRepository(new InMemoryProductRepository(), stats));

    private static Product shirt(int stock) {
        return new Product("SKU1", "Ao-thun", new Money(150000), stock);
    }

    private Product read() {
        return products.findBySku("SKU1").orElseThrow();
    }

    @Test
    @DisplayName("Đọc nhiều lần thì chỉ một lần xuống database")
    void readsOnce() {
        products.insert(shirt(10));
        read();
        read();
        assertEquals(1, stats.count());
    }

    @Test
    @DisplayName("Không tìm thấy thì lần sau vẫn đọc lại")
    void doesNotRememberMissingProducts() {
        assertEquals(Optional.empty(), products.findBySku("SKU1"));
        products.insert(shirt(10));
        assertTrue(products.findBySku("SKU1").isPresent());
    }

    @Test
    @DisplayName("Sau mỗi hàm ghi đều thấy dữ liệu mới")
    void seesEveryChange() {
        products.insert(shirt(10));
        read();

        products.reduceStock("SKU1", 3);
        assertEquals(7, read().getStock());

        products.updateMaxPerOrder("SKU1", 5);
        assertEquals(5, read().getMaxPerOrder());
    }
}
