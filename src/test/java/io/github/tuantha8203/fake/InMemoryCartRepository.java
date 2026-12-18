package io.github.tuantha8203.fake;

import io.github.tuantha8203.model.CartItem;
import io.github.tuantha8203.model.Quantity;
import io.github.tuantha8203.model.ShippingMethod;
import io.github.tuantha8203.model.ShippingMethods;
import io.github.tuantha8203.repository.CartRepository;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class InMemoryCartRepository implements CartRepository {

    private final List<CartItem> items = new ArrayList<>();
    private final Map<String, ShippingMethod> shippingMethods = new HashMap<>();

    @Override
    public int findQuantity(String customer, String sku) {
        return items.stream().filter(item -> isSame(item, customer, sku)).mapToInt(item -> item.quantity().value()).sum();
    }

    @Override
    public List<CartItem> findByCustomer(String customer) {
        return items.stream().filter(item -> item.customer().equals(customer)).sorted(Comparator.comparing(CartItem::sku)).toList();
    }

    @Override
    public void delete(String customer, String sku) {
        items.removeIf(item -> isSame(item, customer, sku));
    }

    @Override
    public ShippingMethod findShippingMethod(String customer) {
        return shippingMethods.getOrDefault(customer, ShippingMethods.DEFAULT);
    }

    @Override
    public void setShippingMethod(String customer, ShippingMethod method) {
        shippingMethods.put(customer, method);
    }

    @Override
    public void clear(String customer) {
        items.removeIf(item -> item.customer().equals(customer));
        shippingMethods.remove(customer);
    }

    @Override
    public void addQuantity(String customer, String sku, Quantity quantity) {
        Quantity total = new Quantity(findQuantity(customer, sku) + quantity.value());
        delete(customer, sku);
        items.add(new CartItem(customer, sku, total));
    }

    private static boolean isSame(CartItem item, String customer, String sku) {
        return item.customer().equals(customer) && item.sku().equals(sku);
    }
}
