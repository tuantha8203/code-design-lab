package io.github.tuantha8203.repository;

import io.github.tuantha8203.model.FlashSale;

import java.util.List;

public interface FlashSaleRepository {

    // Hoặc lưu hết, hoặc không lưu đợt nào
    void insertAll(List<FlashSale> sales);

    // Mọi đợt của sản phẩm, kể cả đã qua và chưa tới. Đợt nào đang chạy thì FlashSale quyết định
    List<FlashSale> findBySku(String sku);
}
