package io.github.tuantha8203.model;

// Không đổi được sau khi tạo, nên dùng chung một object trong cache là an toàn
public class Product {
    private final String sku;
    private final String name;
    private final Money price;
    private final int stock;
    private final int maxPerOrder; // Số lượng tối đa trong một đơn, 0 nghĩa là không giới hạn

    public Product(String sku, String name, Money price, int stock) {
        this(sku, name, price, stock, 0);
    }

    public Product(String sku, String name, Money price, int stock, int maxPerOrder) {
        this.sku = sku;
        this.name = name;
        this.price = price;
        this.stock = stock;
        this.maxPerOrder = maxPerOrder;
    }

    public int getMaxPerOrder() {
        return maxPerOrder;
    }

    public int getStock() {
        return stock;
    }

    public Money getPrice() {
        return price;
    }

    public String getName() {
        return name;
    }

    public String getSku() {
        return sku;
    }
}
