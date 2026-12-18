package io.github.tuantha8203.controller;

import io.github.tuantha8203.model.CouponCode;
import io.github.tuantha8203.model.Money;
import io.github.tuantha8203.model.Order;
import io.github.tuantha8203.model.PriceBreakdown;
import io.github.tuantha8203.model.Product;
import io.github.tuantha8203.model.Quantity;
import io.github.tuantha8203.service.*;

import java.time.LocalDate;

public class ShopController {

    private final ProductService productService;
    private final CartService cartService;
    private final CouponService couponService;
    private final OrderService orderService;
    private final ReportService reportService;
    private final PaymentService paymentService;

    public ShopController(ProductService productService, CartService cartService, CouponService couponService, OrderService orderService, ReportService reportService, PaymentService paymentService) {
        this.productService = productService;
        this.cartService = cartService;
        this.couponService = couponService;
        this.orderService = orderService;
        this.reportService = reportService;
        this.paymentService = paymentService;
    }

    public String handle(String command) {
        String[] parts = command.split(" ");
        // === PAYMENT ===
        if (parts[0].equals("payment") && parts[1].equals("set")) {
            paymentService.setMode(parts[2]);
            return "OK payment " + parts[2];
        }
        // === PRODUCT ===
        if (parts[0].equals("product") && parts[1].equals("add")) {
            String sku = parts[2];
            String name = parts[3];
            long amount = Long.parseLong(parts[4]);
            int stock = Integer.parseInt(parts[5]);
            Money price;
            try {
                price = new Money(amount);
            } catch (IllegalArgumentException e) {
                return "ERROR INVALID_PRICE";
            }
            productService.addProduct(sku, name, price, stock);
            return "OK product " + sku;
        }
        if (parts[0].equals("product") && parts[1].equals("show")) {
            Product product = productService.getProduct(parts[2]);
            if (product == null) {
                return "ERROR PRODUCT_NOT_FOUND";
            }
            return product.getSku() + " " + product.getName() + " " + product.getPrice().amount() + " " + product.getStock();
        }
        // === CART ===
        if (parts[0].equals("cart") && parts[1].equals("add")) {
            String customer = parts[2];
            String sku = parts[3];
            int value = Integer.parseInt(parts[4]);
            Quantity quantity;
            try {
                quantity = new Quantity(value);
            } catch (IllegalArgumentException e) {
                return "ERROR INVALID_QUANTITY";
            }
            try {
                cartService.addToCart(customer, sku, quantity);
            } catch (RuntimeException e) {
                return "ERROR " + e.getMessage();
            }
            return "OK cart " + customer + " " + sku + " " + quantity.value();
        }
        if (parts[0].equals("cart") && parts[1].equals("remove")) {
            String customer = parts[2];
            String sku = parts[3];
            cartService.removeFromCart(customer, sku);
            return "OK cart " + customer + " " + sku + " removed";
        }
        if (parts[0].equals("cart") && parts[1].equals("show")) {
            String customer = parts[2];
            CouponCode couponCode = null;
            if (parts.length == 4) {
                couponCode = new CouponCode(parts[3]);
            }
            PriceBreakdown price;
            try {
                price = cartService.showCart(customer, couponCode);
            } catch (RuntimeException e) {
                return "ERROR " + e.getMessage();
            }
            return "subtotal=" + price.subtotal().amount() + "\n" + "discount=" + price.discount().amount() + "\n" + "shipping=" + price.shipping().amount() + "\n" + "total=" + price.total().amount();
        }
        // === COUPON ===
        if (parts[0].equals("coupon") && parts[1].equals("add")) {
            String code = parts[2];
            String type = parts[3];
            long value = Long.parseLong(parts[4]);
            long maxDiscount = Long.parseLong(parts[5]);
            LocalDate expiresOn = LocalDate.parse(parts[6]);
            long minOrder = Long.parseLong(parts[7]);
            int maxUses = Integer.parseInt(parts[8]);
            try {
                couponService.addCoupon(new CouponCode(code), type, value, maxDiscount, expiresOn, minOrder, maxUses);
            } catch (IllegalArgumentException e) {
                return "ERROR INVALID_COUPON";
            }
            return "OK coupon " + code;
        }
        // === CHECKOUT ===
        if (parts[0].equals("checkout")) {
            String customer = parts[1];
            CouponCode couponCode = null;
            if (parts.length == 3) {
                couponCode = new CouponCode(parts[2]);
            }
            Order order;
            try {
                order = orderService.checkout(customer, couponCode);
            } catch (RuntimeException e) {
                return "ERROR " + e.getMessage();
            }
            return "OK order " + order.id() + " total=" + order.total().amount();
        }
        // === ORDER ===
        if (parts[0].equals("order") && parts[1].equals("show")) {
            long id = Long.parseLong(parts[2]);
            Order order = orderService.getOrder(id);
            if (order == null) {
                return "ERROR ORDER_NOT_FOUND";
            }
            return "order " + order.id() + " " + order.customer() + " " + order.status() + " total=" + order.total().amount();
        }
        if (parts[0].equals("order") && parts[1].equals("ship")) {
            long id = Long.parseLong(parts[2]);
            try {
                orderService.shipOrder(id);
            } catch (RuntimeException e) {
                return "ERROR " + e.getMessage();
            }
            return "OK order " + id + " SHIPPING";
        }
        if (parts[0].equals("order") && parts[1].equals("complete")) {
            long id = Long.parseLong(parts[2]);
            try {
                orderService.completeOrder(id);
            } catch (RuntimeException e) {
                return "ERROR " + e.getMessage();
            }
            return "OK order " + id + " COMPLETED";
        }
        // === REPORT ===
        if (parts[0].equals("report") && parts[1].equals("revenue")) {
            return reportService.revenue(LocalDate.parse(parts[2]));
        }
        if (parts[0].equals("report") && parts[1].equals("top-products")) {
            return reportService.topProducts(Integer.parseInt(parts[2]));
        }
        if (parts[0].equals("report") && parts[1].equals("discounts")) {
            return reportService.discounts();
        }
        if (parts[0].equals("report") && parts[1].equals("export") && parts[2].equals("csv")) {
            return reportService.exportCsv();
        }
        return "ERROR UNKNOWN_COMMAND";
    }
}
