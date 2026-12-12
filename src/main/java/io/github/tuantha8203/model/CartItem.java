package io.github.tuantha8203.model;

public class CartItem {
    private String customer;
    private String sku;
    private int quantity;

    public CartItem() {
    }

    public CartItem(String customer, String sku, int quantity) {
        this.customer = customer;
        this.sku = sku;
        this.quantity = quantity;
    }

    public String getCustomer() {
        return customer;
    }

    public void setCustomer(String customer) {
        this.customer = customer;
    }

    public String getSku() {
        return sku;
    }

    public void setSku(String sku) {
        this.sku = sku;
    }

    public int getQuantity() {
        return quantity;
    }

    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }
}
