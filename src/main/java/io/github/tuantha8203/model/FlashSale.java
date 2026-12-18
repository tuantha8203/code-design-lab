package io.github.tuantha8203.model;

import java.time.LocalDateTime;
import java.util.List;

// Giảm giá một sản phẩm trong một khung giờ. Tính cả lúc from, không tính lúc to
public record FlashSale(String sku, PriceCut cut, LocalDateTime from, LocalDateTime to) {

    public FlashSale {
        if (!to.isAfter(from)) {
            throw new ShopException(ErrorCode.INVALID_TIME_RANGE);
        }
    }

    public boolean isActiveAt(LocalDateTime time) {
        return !time.isBefore(from) && time.isBefore(to);
    }

    // Giá bán tại một thời điểm. Nhiều đợt trùng giờ thì lấy giá thấp nhất, không cộng dồn
    public static Money priceAt(LocalDateTime time, Money listPrice, List<FlashSale> sales) {
        return sales.stream()
                .filter(sale -> sale.isActiveAt(time))
                .map(sale -> sale.cut().applyTo(listPrice))
                .reduce(listPrice, Money::min);
    }
}
