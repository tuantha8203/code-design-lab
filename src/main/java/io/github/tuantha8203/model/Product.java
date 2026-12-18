package io.github.tuantha8203.model;

public class Product {
    private String sku;
    private String name;
    private Money price;
    private int stock;
    private int maxPerOrder; // Số lượng tối đa trong một đơn, 0 nghĩa là không giới hạn

    public Product() {
    }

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

    public void setStock(int stock) {
        this.stock = stock;
    }

    public Money getPrice() {
        return price;
    }

    public void setPrice(Money price) {
        this.price = price;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getSku() {
        return sku;
    }

    public void setSku(String sku) {
        this.sku = sku;
    }
}
