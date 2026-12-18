package io.github.tuantha8203.service;

import io.github.tuantha8203.model.ErrorCode;
import io.github.tuantha8203.model.FlashSale;
import io.github.tuantha8203.model.PriceCut;
import io.github.tuantha8203.model.ShopException;
import io.github.tuantha8203.repository.FlashSaleRepository;
import io.github.tuantha8203.repository.ProductRepository;

import java.time.LocalDateTime;
import java.util.List;

// Đặt lịch flash sale. Giá lúc bán thì xem CartLines
public class FlashSaleService {

    private final FlashSaleRepository flashSaleRepository;
    private final ProductRepository productRepository;

    public FlashSaleService(FlashSaleRepository flashSaleRepository, ProductRepository productRepository) {
        this.flashSaleRepository = flashSaleRepository;
        this.productRepository = productRepository;
    }

    // Trả về số sản phẩm được đặt lịch. Có một SKU sai thì không đặt cho sản phẩm nào
    public int add(PriceCut cut, LocalDateTime from, LocalDateTime to, List<String> skus) {
        if (skus.isEmpty()) {
            throw new IllegalArgumentException("Thiếu SKU cần flash sale");
        }
        return schedule(cut, from, to, skus);
    }

    // Mọi sản phẩm đang có. Sản phẩm thêm sau thì không được giảm
    public int addForAll(PriceCut cut, LocalDateTime from, LocalDateTime to) {
        return schedule(cut, from, to, productRepository.findAllSkus());
    }

    private int schedule(PriceCut cut, LocalDateTime from, LocalDateTime to, List<String> skus) {
        List<FlashSale> sales = skus.stream().distinct().map(sku -> new FlashSale(sku, cut, from, to)).toList();
        for (FlashSale sale : sales) {
            if (productRepository.findBySku(sale.sku()).isEmpty()) {
                throw new ShopException(ErrorCode.PRODUCT_NOT_FOUND);
            }
        }
        flashSaleRepository.insertAll(sales);
        return sales.size();
    }
}
