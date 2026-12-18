package io.github.tuantha8203.fake;

import io.github.tuantha8203.model.FlashSale;
import io.github.tuantha8203.repository.FlashSaleRepository;

import java.util.ArrayList;
import java.util.List;

public class InMemoryFlashSaleRepository implements FlashSaleRepository {

    private final List<FlashSale> sales = new ArrayList<>();

    @Override
    public void insertAll(List<FlashSale> newSales) {
        sales.addAll(newSales);
    }

    @Override
    public List<FlashSale> findBySku(String sku) {
        return sales.stream().filter(sale -> sale.sku().equals(sku)).toList();
    }
}
