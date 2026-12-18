package io.github.tuantha8203.controller;

import io.github.tuantha8203.model.CouponCode;
import io.github.tuantha8203.model.ErrorCode;
import io.github.tuantha8203.model.PriceBreakdown;
import io.github.tuantha8203.model.Quantity;
import io.github.tuantha8203.model.ShippingMethod;
import io.github.tuantha8203.model.ShippingMethods;
import io.github.tuantha8203.model.ShopException;
import io.github.tuantha8203.service.CartService;

import java.util.List;

public class CartCommands implements CommandGroup {

    private final CartService cartService;

    public CartCommands(CartService cartService) {
        this.cartService = cartService;
    }

    @Override
    public String run(String[] parts) {
        if (parts[1].equals("add")) {
            String customer = parts[2];
            String sku = parts[3];
            Quantity quantity = ShopInput.quantity(Integer.parseInt(parts[4]));
            cartService.addToCart(customer, sku, quantity);
            return "OK cart " + customer + " " + sku + " " + quantity.value();
        }
        if (parts[1].equals("remove")) {
            String customer = parts[2];
            String sku = parts[3];
            cartService.removeFromCart(customer, sku);
            return "OK cart " + customer + " " + sku + " removed";
        }
        if (parts[1].equals("shipping")) {
            ShippingMethod method;
            try {
                method = ShippingMethods.byName(parts[3]);
            } catch (IllegalArgumentException e) {
                throw new ShopException(ErrorCode.SHIPPING_METHOD_NOT_FOUND);
            }
            cartService.setShippingMethod(parts[2], method);
            return "OK shipping " + parts[2] + " " + method.name();
        }
        if (parts[1].equals("show")) {
            String customer = parts[2];
            List<CouponCode> couponCodes = ShopInput.couponCodesFrom(parts, 3);
            PriceBreakdown price = cartService.showCart(customer, couponCodes);
            return "subtotal=" + price.subtotal().amount() + "\n" + "discount=" + price.discount().amount() + "\n" + "shipping=" + price.shipping().amount() + "\n" + "total=" + price.total().amount();
        }
        return UNKNOWN_COMMAND;
    }
}
