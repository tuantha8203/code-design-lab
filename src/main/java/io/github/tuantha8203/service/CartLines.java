package io.github.tuantha8203.service;

import io.github.tuantha8203.model.CartItem;
import io.github.tuantha8203.model.ErrorCode;
import io.github.tuantha8203.model.FlashSale;
import io.github.tuantha8203.model.Money;
import io.github.tuantha8203.model.OrderLine;
import io.github.tuantha8203.model.Product;
import io.github.tuantha8203.model.ShopException;
import io.github.tuantha8203.repository.FlashSaleRepository;
import io.github.tuantha8203.repository.ProductRepository;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

// Nơi duy nhất quyết định giá bán của từng sản phẩm trong giỏ. cart show và checkout cùng gọi vào đây nên luôn ra cùng một giá
public class CartLines {

    private final ProductRepository productRepository;
    private final FlashSaleRepository flashSaleRepository;
    private final Clock clock;

    public CartLines(ProductRepository productRepository, FlashSaleRepository flashSaleRepository, Clock clock) {
        this.productRepository = productRepository;
        this.flashSaleRepository = flashSaleRepository;
        this.clock = clock;
    }

    public List<OrderLine> of(List<CartItem> items) {
        // Xem đồng hồ một lần cho cả giỏ, để không có giỏ nào nửa giá flash, nửa giá thường
        LocalDateTime now = LocalDateTime.now(clock);
        List<OrderLine> lines = new ArrayList<>();
        for (CartItem item : items) {
            Product product = productRepository.findBySku(item.sku()).orElseThrow(() -> new ShopException(ErrorCode.PRODUCT_NOT_FOUND));
            Money price = FlashSale.priceAt(now, product.getPrice(), flashSaleRepository.findBySku(item.sku()));
            lines.add(new OrderLine(item.sku(), item.quantity(), price));
        }
        return lines;
    }
}
