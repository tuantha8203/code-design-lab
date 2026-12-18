package io.github.tuantha8203.service;

import io.github.tuantha8203.model.ErrorCode;
import io.github.tuantha8203.model.Money;
import io.github.tuantha8203.model.ShopException;
import io.github.tuantha8203.repository.ProductRepository;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// Đổi giá sản phẩm, có hoàn tác. Đơn đã đặt giữ giá lúc đặt
public class PriceService {

    private static final int MIN_PERCENT = 1;
    private static final int MAX_PERCENT = 90;

    private final ProductRepository productRepository;
    private final UndoHistory history;

    public PriceService(ProductRepository productRepository, UndoHistory history) {
        this.productRepository = productRepository;
        this.history = history;
    }

    public void setPrice(String sku, long amount) {
        if (amount <= 0) {
            throw new ShopException(ErrorCode.INVALID_PRICE);
        }
        change("set " + sku + " " + amount, currentPrices(List.of(sku)), Map.of(sku, new Money(amount)));
    }

    // Trả về số sản phẩm đã đổi. Có một SKU sai thì không đổi sản phẩm nào
    public int discount(int percent, List<String> skus) {
        if (skus.isEmpty()) {
            throw new IllegalArgumentException("Thiếu SKU cần giảm giá");
        }
        return discountEach(percent, skus);
    }

    public int discountAll(int percent) {
        return discountEach(percent, productRepository.findAllSkus());
    }

    private int discountEach(int percent, List<String> skus) {
        if (percent < MIN_PERCENT || percent > MAX_PERCENT) {
            throw new ShopException(ErrorCode.INVALID_PERCENT);
        }
        Map<String, Money> before = currentPrices(skus);
        Map<String, Money> after = new LinkedHashMap<>();
        before.forEach((sku, price) -> after.put(sku, price.percent(100 - percent)));
        change("discount " + percent + "% " + before.size() + " products", before, after);
        return before.size();
    }

    // Chỉ nhớ giá, không nhớ cả sản phẩm, để undo không kéo tồn kho về theo
    private void change(String description, Map<String, Money> before, Map<String, Money> after) {
        history.run(new UndoHistory.Step(description,
                () -> productRepository.updatePrices(after),
                () -> productRepository.updatePrices(before)));
    }

    private Map<String, Money> currentPrices(List<String> skus) {
        Map<String, Money> prices = new LinkedHashMap<>();
        for (String sku : skus) {
            prices.put(sku, productRepository.findBySku(sku).orElseThrow(() -> new ShopException(ErrorCode.PRODUCT_NOT_FOUND)).getPrice());
        }
        return prices;
    }
}
