package io.github.tuantha8203.service;

import io.github.tuantha8203.model.Product;
import io.github.tuantha8203.repository.ProductRepository;

import java.util.*;

// CR13: đổi giá hàng loạt, có hoàn tác / làm lại
public class PriceService {

    // một bước trong lịch sử: giá trước và giá sau của mọi SKU bị chạm
    // undo = ghi lại "before", redo = ghi lại "after"; không cần biết bước là set hay discount
    private record PriceStep(String description, Map<String, Long> before, Map<String, Long> after) {
    }

    private final ProductRepository productRepository;
    private final Deque<PriceStep> undoStack = new ArrayDeque<>();
    private final Deque<PriceStep> redoStack = new ArrayDeque<>();

    public PriceService(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    public void setPrice(String sku, long price) {
        if (price <= 0) {
            throw new RuntimeException("INVALID_PRICE");
        }
        Product product = productRepository.findBySku(sku);
        if (product == null) {
            throw new RuntimeException("PRODUCT_NOT_FOUND");
        }
        Map<String, Long> before = new LinkedHashMap<>();
        before.put(sku, product.getPrice());
        Map<String, Long> after = new LinkedHashMap<>();
        after.put(sku, price);
        record(new PriceStep("set " + sku + " " + price, before, after));
    }

    // skus = ["all"] nghĩa là mọi sản phẩm; trả về số sản phẩm đã đổi
    public int discount(int percent, List<String> skus) {
        if (percent < 1 || percent > 90) {
            throw new RuntimeException("INVALID_PERCENT");
        }
        List<String> targets = (skus.size() == 1 && skus.get(0).equals("all")) ? productRepository.findAllSkus() : skus;

        // kiểm tra MỌI SKU trước khi ghi bất cứ gì; cache (CR8) làm việc đọc lại này gần như miễn phí
        Map<String, Long> before = new LinkedHashMap<>();
        for (String sku : targets) {
            Product product = productRepository.findBySku(sku);
            if (product == null) {
                throw new RuntimeException("PRODUCT_NOT_FOUND");
            }
            before.put(sku, product.getPrice());
        }

        // giá mới làm tròn xuống: undo KHÔNG được tính ngược từ đây, mà dùng lại "before"
        Map<String, Long> after = new LinkedHashMap<>();
        for (Map.Entry<String, Long> entry : before.entrySet()) {
            after.put(entry.getKey(), entry.getValue() * (100 - percent) / 100);
        }

        record(new PriceStep("discount " + percent + "% " + before.size() + " products", before, after));
        return before.size();
    }

    // trả về mô tả của bước vừa hoàn tác
    public String undo() {
        PriceStep step = undoStack.peek();
        if (step == null) {
            throw new RuntimeException("NOTHING_TO_UNDO");
        }
        // ghi xong mới chuyển bước sang stack kia: ghi lỗi thì lịch sử giữ nguyên
        productRepository.updatePrices(step.before());
        undoStack.pop();
        redoStack.push(step);
        return step.description();
    }

    // trả về mô tả của bước vừa làm lại
    public String redo() {
        PriceStep step = redoStack.peek();
        if (step == null) {
            throw new RuntimeException("NOTHING_TO_REDO");
        }
        productRepository.updatePrices(step.after());
        redoStack.pop();
        undoStack.push(step);
        return step.description();
    }

    // thao tác mới: ghi, đẩy vào lịch sử, xoá danh sách redo
    private void record(PriceStep step) {
        productRepository.updatePrices(step.after());
        undoStack.push(step);
        redoStack.clear();
    }
}