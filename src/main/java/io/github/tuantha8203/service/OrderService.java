package io.github.tuantha8203.service;

import io.github.tuantha8203.model.*;
import io.github.tuantha8203.repository.CartRepository;
import io.github.tuantha8203.repository.CouponRepository;
import io.github.tuantha8203.repository.OrderRepository;
import io.github.tuantha8203.repository.ProductRepository;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class OrderService {

    private final OrderRepository orderRepository;
    private final CartRepository cartRepository;
    private final ProductRepository productRepository;
    private final CouponRepository couponRepository;
    private final PaymentService paymentService;
    private final EmailService emailService;

    public OrderService(OrderRepository orderRepository, CartRepository cartRepository, ProductRepository productRepository, CouponRepository couponRepository, PaymentService paymentService, EmailService emailService) {
        this.orderRepository = orderRepository;
        this.cartRepository = cartRepository;
        this.productRepository = productRepository;
        this.couponRepository = couponRepository;
        this.paymentService = paymentService;
        this.emailService = emailService;
    }

    // couponCode có thể null
    public Order checkout(String customer, CouponCode couponCode) {
        List<CartItem> items = cartRepository.findByCustomer(customer);
        if (items.isEmpty()) {
            throw new RuntimeException("CART_EMPTY");
        }

        Money subtotal = new Money(0);
        List<OrderLine> lines = new ArrayList<>();
        for (CartItem item : items) {
            Product product = productRepository.findBySku(item.sku());
            if (product.getStock() < item.quantity().value()) {
                throw new RuntimeException("OUT_OF_STOCK");
            }
            subtotal = subtotal.plus(product.getPrice().times(item.quantity().value()));
            lines.add(new OrderLine(item.sku(), item.quantity(), product.getPrice()));
        }

        // 3. kiểm tra mã và tính discount
        Money discount = new Money(0);
        if (couponCode != null) {
            Coupon coupon = couponRepository.findByCode(couponCode);
            if (coupon == null) {
                throw new RuntimeException("COUPON_NOT_FOUND");
            }
            if (LocalDate.now().isAfter(coupon.getExpiresOn())) {
                throw new RuntimeException("COUPON_EXPIRED");
            }
            if (subtotal.isLessThan(coupon.getMinOrder())) {
                throw new RuntimeException("COUPON_MIN_ORDER_NOT_MET");
            }
            if (orderRepository.countByCustomerAndCoupon(customer, couponCode) > 0) {
                throw new RuntimeException("COUPON_ALREADY_USED");
            }
            if (orderRepository.countByCoupon(couponCode) >= coupon.getMaxUses()) {
                throw new RuntimeException("COUPON_USAGE_LIMIT_REACHED");
            }
            if (coupon.getType().equals("PERCENT")) {
                discount = subtotal.percent(coupon.getValue());
                if (coupon.getMaxDiscount().amount() > 0) {
                    discount = discount.min(coupon.getMaxDiscount());
                }
            } else if (coupon.getType().equals("FIXED")) {
                // Không giảm quá tạm tính
                discount = new Money(coupon.getValue()).min(subtotal);
            }
        }

        Money shipping = new Money(30000);
        Money total = subtotal.minus(discount).plus(shipping);

        // 4. thanh toán
        if (!paymentService.pay(total)) {
            throw new RuntimeException("PAYMENT_FAILED");
        }

        // 5. lưu đơn
        Order order = new Order(0, customer, "PAID", couponCode, subtotal, discount, shipping, total, LocalDate.now(), lines);
        Order savedOrder = order.withId(orderRepository.insert(order));

        // 6. lưu dòng hàng, trừ kho
        for (OrderLine line : savedOrder.lines()) {
            orderRepository.insertLine(savedOrder.id(), line);
            productRepository.reduceStock(line.sku(), line.quantity().value());
        }

        // 7. xoá giỏ, gửi email
        cartRepository.deleteByCustomer(customer);
        emailService.sendOrderConfirmation(customer, savedOrder.id(), total);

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
