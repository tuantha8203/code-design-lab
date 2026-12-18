package io.github.tuantha8203.service;

import io.github.tuantha8203.model.*;
import io.github.tuantha8203.repository.CartRepository;
import io.github.tuantha8203.repository.OrderRepository;
import io.github.tuantha8203.repository.ProductRepository;
import io.github.tuantha8203.service.checkout.CheckoutRequest;
import io.github.tuantha8203.service.checkout.CheckoutRules;
import io.github.tuantha8203.service.checkout.PricedCheckout;

import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class OrderService {

    private final OrderRepository orderRepository;
    private final CartRepository cartRepository;
    private final ProductRepository productRepository;
    private final CheckoutRules checkoutRules;
    private final PricingService pricingService;
    private final PaymentService paymentService;
    private final Notifier notifier;
    private final Clock clock;

    public OrderService(OrderRepository orderRepository, CartRepository cartRepository, ProductRepository productRepository, CheckoutRules checkoutRules, PricingService pricingService, PaymentService paymentService, Notifier notifier, Clock clock) {
        this.orderRepository = orderRepository;
        this.cartRepository = cartRepository;
        this.productRepository = productRepository;
        this.checkoutRules = checkoutRules;
        this.pricingService = pricingService;
        this.paymentService = paymentService;
        this.notifier = notifier;
        this.clock = clock;
    }

    // couponCodes rỗng nghĩa là không dùng mã
    public Order checkout(String customer, List<CouponCode> couponCodes) {
        List<CartItem> items = cartRepository.findByCustomer(customer);
        checkoutRules.check(new CheckoutRequest(customer, items));

        List<OrderLine> lines = new ArrayList<>();
        for (CartItem item : items) {
            Product product = findProduct(item.sku());
            lines.add(new OrderLine(item.sku(), item.quantity(), product.getPrice()));
        }

        // 3. kiểm tra mã và tính tiền
        ShippingMethod shippingMethod = cartRepository.findShippingMethod(customer);
        PricedCart pricedCart = pricingService.price(customer, new PricingInput(lines, shippingMethod), couponCodes);
        PriceBreakdown price = pricedCart.price();

        checkoutRules.check(new PricedCheckout(customer, price.total()));

        // 4. thanh toán
        if (!paymentService.pay(price.total())) {
            throw new ShopException(ErrorCode.PAYMENT_FAILED);
        }

        // 5. lưu đơn
        Order order = new Order(0, customer, "PAID", pricedCart.coupons(), shippingMethod, price, LocalDate.now(clock), lines);
        Order savedOrder = order.withId(orderRepository.insert(order));

        // 6. lưu mã đã dùng, dòng hàng, trừ kho
        for (AppliedCoupon coupon : savedOrder.coupons()) {
            orderRepository.insertCoupon(savedOrder.id(), coupon);
        }
        for (OrderLine line : savedOrder.lines()) {
            orderRepository.insertLine(savedOrder.id(), line);
            productRepository.reduceStock(line.sku(), line.quantity().value());
        }

        // 7. xoá giỏ, gửi email
        cartRepository.clear(customer);
        notifier.sendOrderConfirmation(customer, savedOrder.id(), price.total());

        return savedOrder;
    }

    public void shipOrder(long id) {
        getOrder(id);
        orderRepository.updateStatus(id, "SHIPPING");
    }

    public void completeOrder(long id) {
        getOrder(id);
        orderRepository.updateStatus(id, "COMPLETED");
    }

    public Order getOrder(long id) {
        return orderRepository.findById(id).orElseThrow(() -> new ShopException(ErrorCode.ORDER_NOT_FOUND));
    }

    private Product findProduct(String sku) {
        return productRepository.findBySku(sku).orElseThrow(() -> new ShopException(ErrorCode.PRODUCT_NOT_FOUND));
    }
}
