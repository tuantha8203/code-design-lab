package io.github.tuantha8203.controller;

import io.github.tuantha8203.model.CouponCode;
import io.github.tuantha8203.model.ErrorCode;
import io.github.tuantha8203.model.Money;
import io.github.tuantha8203.model.Order;
import io.github.tuantha8203.model.PriceBreakdown;
import io.github.tuantha8203.model.Product;
import io.github.tuantha8203.model.Quantity;
import io.github.tuantha8203.model.ShippingMethod;
import io.github.tuantha8203.model.ShippingMethods;
import io.github.tuantha8203.model.ShopException;
import io.github.tuantha8203.service.*;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;

public class ShopController {

    private static final System.Logger LOG = System.getLogger(ShopController.class.getName());

    private final ProductService productService;
    private final CartService cartService;
    private final CouponService couponService;
    private final OrderService orderService;
    private final ReportService reportService;
    private final PaymentService paymentService;
    private final PaymentSimulator paymentSimulator;
    private final SmsSimulator smsSimulator;
    private final CustomerService customerService;
    private final ShopStatus shopStatus;
    private final CallLog callLog;
    private final ProductQueryStats productQueryStats;

    public ShopController(ProductService productService, CartService cartService, CouponService couponService, OrderService orderService, ReportService reportService, PaymentService paymentService, PaymentSimulator paymentSimulator, SmsSimulator smsSimulator, CustomerService customerService, ShopStatus shopStatus, CallLog callLog, ProductQueryStats productQueryStats) {
        this.productService = productService;
        this.cartService = cartService;
        this.couponService = couponService;
        this.orderService = orderService;
        this.reportService = reportService;
        this.paymentService = paymentService;
        this.paymentSimulator = paymentSimulator;
        this.smsSimulator = smsSimulator;
        this.customerService = customerService;
        this.shopStatus = shopStatus;
        this.callLog = callLog;
        this.productQueryStats = productQueryStats;
    }

    // Nơi duy nhất đổi lỗi thành chuỗi cho khách
    public String handle(String command) {
        try {
            return dispatch(command);
        } catch (ShopException e) {
            return "ERROR " + e.code();
        } catch (RuntimeException e) {
            // Lỗi hạ tầng (RepositoryException) hoặc bug. Khách không cần biết chi tiết, nhưng log phải có
            LOG.log(System.Logger.Level.ERROR, "Lỗi ngoài dự kiến khi chạy lệnh: " + command, e);
            return "ERROR INTERNAL_ERROR";
        }
    }

    private String dispatch(String command) {
        String[] parts = command.split(" ");
        // === PAYMENT ===
        if (parts[0].equals("payment") && parts[1].equals("set") && parts[2].equals("down")) {
            int times = Integer.parseInt(parts[3]);
            paymentSimulator.setDown(times);
            return "OK payment down " + times;
        }
        if (parts[0].equals("payment") && parts[1].equals("set")) {
            paymentSimulator.setMode(parts[2]);
            return "OK payment " + parts[2];
        }
        if (parts[0].equals("payment") && parts[1].equals("gateway")) {
            paymentService.selectGateway(parts[2]);
            return "OK payment gateway " + parts[2];
        }
        // === SMS ===
        if (parts[0].equals("sms") && parts[1].equals("set") && parts[2].equals("down")) {
            int times = Integer.parseInt(parts[3]);
            smsSimulator.setDown(times);
            return "OK sms down " + times;
        }
        if (parts[0].equals("sms") && parts[1].equals("set") && (parts[2].equals("ok") || parts[2].equals("fail"))) {
            smsSimulator.setBroken(parts[2].equals("fail"));
            return "OK sms " + parts[2];
        }
        // === VẬN HÀNH ===
        if (parts[0].equals("log") && parts[1].equals("show")) {
            return callLog.show();
        }
        if (parts[0].equals("stats") && parts[1].equals("product-queries")) {
            return "product-queries " + productQueryStats.count();
        }
        if (parts[0].equals("stats") && parts[1].equals("reset")) {
            productQueryStats.reset();
            return "OK stats reset";
        }
        // === SHOP ===
        if (parts[0].equals("shop") && parts[1].equals("maintenance") && (parts[2].equals("on") || parts[2].equals("off"))) {
            shopStatus.setMaintenance(parts[2].equals("on"));
            return "OK maintenance " + parts[2];
        }
        // === CUSTOMER ===
        if (parts[0].equals("customer") && parts[1].equals("block")) {
            customerService.block(parts[2]);
            return "OK customer " + parts[2] + " blocked";
        }
        if (parts[0].equals("customer") && parts[1].equals("unblock")) {
            customerService.unblock(parts[2]);
            return "OK customer " + parts[2] + " unblocked";
        }
        if (parts[0].equals("points") && parts[1].equals("show")) {
            return "points " + parts[2] + " " + customerService.getPoints(parts[2]);
        }
        // === PRODUCT ===
        if (parts[0].equals("product") && parts[1].equals("limit")) {
            int limit = Integer.parseInt(parts[3]);
            productService.setLimit(parts[2], limit);
            return "OK product " + parts[2] + " limit " + limit;
        }
        if (parts[0].equals("product") && parts[1].equals("add")) {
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
        if (parts[0].equals("product") && parts[1].equals("show")) {
            Product product = productService.getProduct(parts[2]);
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
                throw new ShopException(ErrorCode.INVALID_QUANTITY);
            }
            cartService.addToCart(customer, sku, quantity);
            return "OK cart " + customer + " " + sku + " " + quantity.value();
        }
        if (parts[0].equals("cart") && parts[1].equals("remove")) {
            String customer = parts[2];
            String sku = parts[3];
            cartService.removeFromCart(customer, sku);
            return "OK cart " + customer + " " + sku + " removed";
        }
        if (parts[0].equals("cart") && parts[1].equals("shipping")) {
            ShippingMethod method;
            try {
                method = ShippingMethods.byName(parts[3]);
            } catch (IllegalArgumentException e) {
                throw new ShopException(ErrorCode.SHIPPING_METHOD_NOT_FOUND);
            }
            cartService.setShippingMethod(parts[2], method);
            return "OK shipping " + parts[2] + " " + method.name();
        }
        if (parts[0].equals("cart") && parts[1].equals("show")) {
            String customer = parts[2];
            List<CouponCode> couponCodes = couponCodesFrom(parts, 3);
            PriceBreakdown price = cartService.showCart(customer, couponCodes);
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
                throw new ShopException(ErrorCode.INVALID_COUPON);
            }
            return "OK coupon " + code;
        }
        // === CHECKOUT ===
        if (parts[0].equals("checkout")) {
            String customer = parts[1];
            List<CouponCode> couponCodes = couponCodesFrom(parts, 2);
            Order order = orderService.checkout(customer, couponCodes);
            return "OK order " + order.id() + " total=" + order.price().total().amount();
        }
        // === ORDER ===
        if (parts[0].equals("order") && parts[1].equals("show")) {
            long id = Long.parseLong(parts[2]);
            Order order = orderService.getOrder(id);
            return "order " + order.id() + " " + order.customer() + " " + order.status() + " total=" + order.price().total().amount();
        }
        if (parts[0].equals("order") && parts[1].equals("ship")) {
            long id = Long.parseLong(parts[2]);
            orderService.shipOrder(id);
            return "OK order " + id + " SHIPPING";
        }
        if (parts[0].equals("order") && parts[1].equals("complete")) {
            long id = Long.parseLong(parts[2]);
            orderService.completeOrder(id);
            return "OK order " + id + " COMPLETED";
        }
        if (parts[0].equals("order") && parts[1].equals("cancel")) {
            long id = Long.parseLong(parts[2]);
            orderService.cancelOrder(id);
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
        return "ERROR UNKNOWN_COMMAND";
    }

    // Mọi phần từ vị trí start trở đi là mã giảm giá. Có được dùng chung hay không thì CouponCombination quyết định
    private static List<CouponCode> couponCodesFrom(String[] parts, int start) {
        return Arrays.stream(parts).skip(start).map(CouponCode::new).toList();
    }
}
