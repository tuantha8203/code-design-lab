package io.github.tuantha8203.controller;

import io.github.tuantha8203.model.ErrorCode;
import io.github.tuantha8203.model.Money;
import io.github.tuantha8203.model.Product;
import io.github.tuantha8203.model.ShopException;
import io.github.tuantha8203.service.ProductService;

public class ProductCommands implements CommandGroup {

    private final ProductService productService;

    public ProductCommands(ProductService productService) {
        this.productService = productService;
    }

    @Override
    public String run(String[] parts) {
        if (parts[1].equals("limit")) {
            int limit = Integer.parseInt(parts[3]);
            productService.setLimit(parts[2], limit);
            return "OK product " + parts[2] + " limit " + limit;
        }
        if (parts[1].equals("add")) {
            String sku = parts[2];
            String name = parts[3];
            long amount = Long.parseLong(parts[4]);
            int stock = Integer.parseInt(parts[5]);
            Money price;
            try {
                price = new Money(amount);
            } catch (IllegalArgumentException e) {
                throw new ShopException(ErrorCode.INVALID_PRICE);
            }
            productService.addProduct(sku, name, price, stock);
            return "OK product " + sku;
        }
        if (parts[1].equals("show")) {
            Product product = productService.getProduct(parts[2]);
            return product.getSku() + " " + product.getName() + " " + product.getPrice().amount() + " " + product.getStock();
        }
        return UNKNOWN_COMMAND;
    }
}
