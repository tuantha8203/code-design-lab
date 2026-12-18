package io.github.tuantha8203.service;

import io.github.tuantha8203.model.*;
import io.github.tuantha8203.repository.CartRepository;
import io.github.tuantha8203.repository.OrderRepository;
import io.github.tuantha8203.repository.ProductRepository;

import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class OrderService {

    private final OrderRepository orderRepository;
    private final CartRepository cartRepository;
    private final ProductRepository productRepository;
    private final PricingService pricingService;
    private final PaymentService paymentService;
    private final Notifier notifier;
    private final Clock clock;

    public OrderService(OrderRepository orderRepository, CartRepository cartRepository, ProductRepository productRepository, PricingService pricingService, PaymentService paymentService, Notifier notifier, Clock clock) {
        this.orderRepository = orderRepository;
        this.cartRepository = cartRepository;
        this.productRepository = productRepository;
        this.pricingService = pricingService;
        this.paymentService = paymentService;
        this.notifier = notifier;
        this.clock = clock;
    }

    // couponCode có thể null
    public Order checkout(String customer, CouponCode couponCode) {
        List<CartItem> items = cartRepository.findByCustomer(customer);
        if (items.isEmpty()) {
            throw new RuntimeException("CART_EMPTY");
        }

        List<OrderLine> lines = new ArrayList<>();
        for (CartItem item : items) {
            Product product = productRepository.findBySku(item.sku());
            if (product.getStock() < item.quantity().value()) {
                throw new RuntimeException("OUT_OF_STOCK");
            }
            lines.add(new OrderLine(item.sku(), item.quantity(), product.getPrice()));
        }

        // 3. kiểm tra mã và tính tiền
        PriceBreakdown price = pricingService.price(customer, lines, couponCode);

        // 4. thanh toán
        if (!paymentService.pay(price.total())) {
            throw new RuntimeException("PAYMENT_FAILED");
        }

        // 5. lưu đơn
        Order order = new Order(0, customer, "PAID", couponCode, price.subtotal(), price.discount(), price.shipping(), price.total(), LocalDate.now(clock), lines);
        Order savedOrder = order.withId(orderRepository.insert(order));

        // 6. lưu dòng hàng, trừ kho
        for (OrderLine line : savedOrder.lines()) {
            orderRepository.insertLine(savedOrder.id(), line);
            productRepository.reduceStock(line.sku(), line.quantity().value());
        }

        // 7. xoá giỏ, gửi email
        cartRepository.deleteByCustomer(customer);
        notifier.sendOrderConfirmation(customer, savedOrder.id(), price.total());

        return savedOrder;
    }

    public void shipOrder(long id) {
        Order order = orderRepository.findById(id);
        if (order == null) {
            throw new RuntimeException("ORDER_NOT_FOUND");
        }
        orderRepository.updateStatus(id, "SHIPPING");
    }

    public void completeOrder(long id) {
        Order order = orderRepository.findById(id);
        if (order == null) {
            throw new RuntimeException("ORDER_NOT_FOUND");
        }
        orderRepository.updateStatus(id, "COMPLETED");
    }

    public Order getOrder(long id) {
        return orderRepository.findById(id);
    }
}
