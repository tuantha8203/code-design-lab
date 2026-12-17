package io.github.tuantha8203.controller;

import io.github.tuantha8203.model.Order;
import io.github.tuantha8203.model.Product;
import io.github.tuantha8203.service.*;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;

public class ShopController {

    private final ProductService productService;
    private final CartService cartService;
    private final CouponService couponService;
    private final OrderService orderService;
    private final ReportService reportService;
    private final PaymentService paymentService;
    private final SmsService smsService;
    private final CustomerService customerService;
    private final CallLog callLog;
    private final PriceService priceService;

    public ShopController(ProductService productService, CartService cartService, CouponService couponService, OrderService orderService, ReportService reportService, PaymentService paymentService, SmsService smsService, CustomerService customerService, CallLog callLog, PriceService priceService) {
        this.productService = productService;
        this.cartService = cartService;
        this.couponService = couponService;
        this.orderService = orderService;
        this.reportService = reportService;
        this.paymentService = paymentService;
        this.smsService = smsService;
        this.customerService = customerService;
        this.callLog = callLog;
        this.priceService = priceService;
    }

    public String handle(String command) {
        String[] parts = command.split(" ");
        // === PAYMENT ===
        if (parts[0].equals("payment") && parts[1].equals("set")) {
            // CR8: payment set down <n>
            if (parts[2].equals("down")) {
                int count = Integer.parseInt(parts[3]);
                paymentService.setDown(count);
                return "OK payment down " + count;
            }
            paymentService.setMode(parts[2]);
            return "OK payment " + parts[2];
        }
        if (parts[0].equals("payment") && parts[1].equals("gateway")) {
            paymentService.setGateway(parts[2]);
            return "OK payment gateway " + parts[2];
        }
        // === PRODUCT ===
        if (parts[0].equals("product") && parts[1].equals("add")) {
            String sku = parts[2];
            String name = parts[3];
            long price = Long.parseLong(parts[4]);
            int stock = Integer.parseInt(parts[5]);
            productService.addProduct(sku, name, price, stock);
            return "OK product " + sku;
        }
        if (parts[0].equals("product") && parts[1].equals("show")) {
            Product product = productService.getProduct(parts[2]);
            if (product == null) {
                return "ERROR PRODUCT_NOT_FOUND";
            }
            return product.getSku() + " " + product.getName() + " " + product.getPrice() + " " + product.getStock();
        }
        // === CART ===
        if (parts[0].equals("cart") && parts[1].equals("add")) {
            String customer = parts[2];
            String sku = parts[3];
            int quantity = Integer.parseInt(parts[4]);
            try {
                cartService.addToCart(customer, sku, quantity);
            } catch (RuntimeException e) {
                return "ERROR " + e.getMessage();
            }
            return "OK cart " + customer + " " + sku + " " + quantity;
        }
        if (parts[0].equals("cart") && parts[1].equals("remove")) {
            String customer = parts[2];
            String sku = parts[3];
            cartService.removeFromCart(customer, sku);
            return "OK cart " + customer + " " + sku + " removed";
        }
        if (parts[0].equals("cart") && parts[1].equals("show")) {
            String customer = parts[2];
            String[] couponCodes = Arrays.copyOfRange(parts, 3, parts.length);
            long[] result;
            try {
                result = cartService.showCart(customer, couponCodes);
            } catch (RuntimeException e) {
                return "ERROR " + e.getMessage();
            }
            return "subtotal=" + result[0] + "\n" + "discount=" + result[1] + "\n" + "shipping=" + result[2] + "\n" + "total=" + result[3];
        }
        if (parts[0].equals("cart") && parts[1].equals("shipping")) {
            String customer = parts[2];
            String method = parts[3];
            try {
                cartService.setShippingMethod(customer, method);
            } catch (RuntimeException e) {
                return "ERROR " + e.getMessage();
            }
            return "OK shipping " + customer + " " + method;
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
            couponService.addCoupon(code, type, value, maxDiscount, expiresOn, minOrder, maxUses);
            return "OK coupon " + code;
        }
        // === CHECKOUT ===
        if (parts[0].equals("checkout")) {
            String customer = parts[1];
            String[] couponCodes = Arrays.copyOfRange(parts, 2, parts.length);
            Order order;
            try {
                order = orderService.checkout(customer, couponCodes);
            } catch (RuntimeException e) {
                return "ERROR " + e.getMessage();
            }
            return "OK order " + order.getId() + " total=" + order.getTotal();
        }
        // === ORDER ===
        if (parts[0].equals("order") && parts[1].equals("show")) {
            long id = Long.parseLong(parts[2]);
            Order order = orderService.getOrder(id);
            if (order == null) {
                return "ERROR ORDER_NOT_FOUND";
            }
            return "order " + order.getId() + " " + order.getCustomer() + " " + order.getStatus() + " total=" + order.getTotal();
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
        if (parts[0].equals("order") && parts[1].equals("cancel")) {
            long id = Long.parseLong(parts[2]);
            try {
                orderService.cancelOrder(id);
            } catch (RuntimeException e) {
                return "ERROR " + e.getMessage();
            }
            return "OK order " + id + " CANCELLED";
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
        if (parts[0].equals("report") && parts[1].equals("export") && parts[2].equals("json")) {
            return reportService.exportJson();
        }
        // === PAYMENT GATEWAY ===
        if (parts[0].equals("sms") && parts[1].equals("set")) {
            // CR8: sms set down <n>
            if (parts[2].equals("down")) {
                int count = Integer.parseInt(parts[3]);
                smsService.setDown(count);
                return "OK sms down " + count;
            }
            smsService.setMode(parts[2]);
            return "OK sms " + parts[2];
        }
        if (parts[0].equals("points") && parts[1].equals("show")) {
            String customer = parts[2];
            return "points " + customer + " " + customerService.getPoints(customer);
        }
        // === CR8: LOG, STATS ===
        if (parts[0].equals("log") && parts[1].equals("show")) {
            return callLog.show();
        }
        if (parts[0].equals("stats") && parts[1].equals("product-queries")) {
            return "product-queries " + productService.productQueries();
        }
        if (parts[0].equals("stats") && parts[1].equals("reset")) {
            productService.resetStats();
            return "OK stats reset";
        }
        // === CR11: LUẬT TRƯỚC CHECKOUT ===
        if (parts[0].equals("shop") && parts[1].equals("maintenance")) {
            orderService.setMaintenance(parts[2].equals("on"));
            return "OK maintenance " + parts[2];
        }
        if (parts[0].equals("customer") && parts[1].equals("block")) {
            customerService.block(parts[2]);
            return "OK customer " + parts[2] + " blocked";
        }
        if (parts[0].equals("customer") && parts[1].equals("unblock")) {
            customerService.unblock(parts[2]);
            return "OK customer " + parts[2] + " unblocked";
        }
        if (parts[0].equals("product") && parts[1].equals("limit")) {
            String sku = parts[2];
            int limit = Integer.parseInt(parts[3]);
            try {
                productService.setLimit(sku, limit);
            } catch (RuntimeException e) {
                return "ERROR " + e.getMessage();
            }
            return "OK product " + sku + " limit " + limit;
        }
        // === CR13: ĐỔI GIÁ, HOÀN TÁC ===
        if (parts[0].equals("price") && parts[1].equals("set")) {
            String sku = parts[2];
            long price = Long.parseLong(parts[3]);
            try {
                priceService.setPrice(sku, price);
            } catch (RuntimeException e) {
                return "ERROR " + e.getMessage();
            }
            return "OK price " + sku + " " + price;
        }
        if (parts[0].equals("price") && parts[1].equals("discount")) {
            int percent = Integer.parseInt(parts[2]);
            List<String> skus = Arrays.asList(Arrays.copyOfRange(parts, 3, parts.length));
            int count;
            try {
                count = priceService.discount(percent, skus);
            } catch (RuntimeException e) {
                return "ERROR " + e.getMessage();
            }
            return "OK price discount " + percent + "% " + count + " products";
        }
        if (parts[0].equals("price") && parts[1].equals("undo")) {
            try {
                return "OK undo " + priceService.undo();
            } catch (RuntimeException e) {
                return "ERROR " + e.getMessage();
            }
        }
        if (parts[0].equals("price") && parts[1].equals("redo")) {
            try {
                return "OK redo " + priceService.redo();
            } catch (RuntimeException e) {
                return "ERROR " + e.getMessage();
            }
        }
        return "ERROR UNKNOWN_COMMAND";
    }
}
