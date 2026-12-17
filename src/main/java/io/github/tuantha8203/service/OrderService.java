package io.github.tuantha8203.service;

import io.github.tuantha8203.model.*;
import io.github.tuantha8203.repository.*;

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
    private final SmsService smsService;
    private final CustomerRepository customerRepository;
    // CR11: đơn đầu tiên không được vượt số tiền này
    private static final long FIRST_ORDER_MAX_TOTAL = 3_000_000;
    // CR11: bảo trì thì không ai checkout được; không cần giữ khi khởi động lại
    private boolean maintenance = false;

    public OrderService(OrderRepository orderRepository, CartRepository cartRepository, ProductRepository productRepository, CouponRepository couponRepository, PaymentService paymentService, EmailService emailService, SmsService smsService, CustomerRepository customerRepository) {
        this.orderRepository = orderRepository;
        this.cartRepository = cartRepository;
        this.productRepository = productRepository;
        this.couponRepository = couponRepository;
        this.paymentService = paymentService;
        this.emailService = emailService;
        this.smsService = smsService;
        this.customerRepository = customerRepository;
    }

    // CR11
    public void setMaintenance(boolean maintenance) {
        this.maintenance = maintenance;
    }

    // couponCodes có thể rỗng (không dùng mã), tối đa 1 mã giảm tiền + 1 mã ship
    public Order checkout(String customer, String[] couponCodes) {
        // CR11 luật 1: bảo trì
        checkShopOpen();

        List<CartItem> items = cartRepository.findByCustomer(customer);
        if (items.isEmpty()) {
            throw new RuntimeException("CART_EMPTY");
        }

        // CR11 luật 3, 4: khách bị khoá, giới hạn số lượng (trước khi xét hết hàng)
        checkNotBlocked(customer);
        checkQuantityLimits(items);

        long subtotal = 0;
        int totalQuantity = 0; // CR10: EXPRESS tính phí theo tổng số lượng
        for (CartItem item : items) {
            Product product = productRepository.findBySku(item.getSku());
            if (product.getStock() < item.getQuantity()) {
                throw new RuntimeException("OUT_OF_STOCK");
            }
            subtotal += product.getPrice() * item.getQuantity();
            totalQuantity += item.getQuantity();
        }

        // 3. kiểm tra mã và tính discount
        List<Coupon> coupons = new ArrayList<>();
        for (String code : couponCodes) {
            Coupon coupon = couponRepository.findByCode(code);
            if (coupon == null) {
                throw new RuntimeException("COUPON_NOT_FOUND");
            }
            coupons.add(coupon);
        }
        if (coupons.size() > 2) {
            throw new RuntimeException("COUPON_COMBINATION_NOT_ALLOWED");
        }
        Coupon moneyCoupon = null;
        Coupon shipCoupon = null;
        for (Coupon coupon : coupons) {
            if (coupon.getType().equals("FREESHIP")) {
                if (shipCoupon != null) {
                    throw new RuntimeException("COUPON_COMBINATION_NOT_ALLOWED");
                }
                shipCoupon = coupon;
            } else {
                if (moneyCoupon != null) {
                    throw new RuntimeException("COUPON_COMBINATION_NOT_ALLOWED");
                }
                moneyCoupon = coupon;
            }
        }

        // 4. mã giảm tiền: kiểm tra luật, tính discount
        long discount = 0;
        if (moneyCoupon != null) {
            if (LocalDate.now().isAfter(moneyCoupon.getExpiresOn())) {
                throw new RuntimeException("COUPON_EXPIRED");
            }
            if (subtotal < moneyCoupon.getMinOrder()) {
                throw new RuntimeException("COUPON_MIN_ORDER_NOT_MET");
            }
            if (orderRepository.countByCustomerAndCoupon(customer, moneyCoupon.getCode()) > 0) {
                throw new RuntimeException("COUPON_ALREADY_USED");
            }
            if (orderRepository.countByCoupon(moneyCoupon.getCode()) >= moneyCoupon.getMaxUses()) {
                throw new RuntimeException("COUPON_USAGE_LIMIT_REACHED");
            }
            if (moneyCoupon.getType().equals("PERCENT")) {
                discount = subtotal * moneyCoupon.getValue() / 100;
                if (moneyCoupon.getMaxDiscount() > 0 && discount > moneyCoupon.getMaxDiscount()) {
                    discount = moneyCoupon.getMaxDiscount();
                }
            } else if (moneyCoupon.getType().equals("FIXED")) {
                discount = moneyCoupon.getValue();
                if (discount > subtotal) {
                    discount = subtotal;
                }
            } else if (moneyCoupon.getType().equals("BUY2GET1")) {
                for (CartItem item : items) {
                    Product product = productRepository.findBySku(item.getSku());
                    discount += (item.getQuantity() / 3) * product.getPrice();
                }
            }
        }

        // CR10: phí ship theo phương thức giao của giỏ
        String shippingMethod = cartRepository.findShippingMethod(customer);
        long shipping = ShippingFee.fee(shippingMethod, totalQuantity);
        if (shipCoupon != null) {
            if (LocalDate.now().isAfter(shipCoupon.getExpiresOn())) {
                throw new RuntimeException("COUPON_EXPIRED");
            }
            if (subtotal - discount < shipCoupon.getMinOrder()) {
                throw new RuntimeException("COUPON_MIN_ORDER_NOT_MET");
            }
            if (orderRepository.countByCustomerAndCoupon(customer, shipCoupon.getCode()) > 0) {
                throw new RuntimeException("COUPON_ALREADY_USED");
            }
            if (orderRepository.countByCoupon(shipCoupon.getCode()) >= shipCoupon.getMaxUses()) {
                throw new RuntimeException("COUPON_USAGE_LIMIT_REACHED");
            }
            shipping = ShippingFee.applyFreeship(shippingMethod, shipping);
        }
        long total = subtotal - discount + shipping;
        // CR11 luật 7: đơn đầu tiên (cần total nên phải đứng sau khi tính giá, trước thanh toán)
        checkFirstOrderLimit(customer, total);

        // 4. thanh toán
        if (!paymentService.pay(total)) {
            throw new RuntimeException("PAYMENT_FAILED");
        }

        // 5. lưu đơn
        Order order = new Order(0, customer, "PAID", null, subtotal, discount, shipping, total, LocalDate.now(), paymentService.getGateway(), shippingMethod);
        long orderId = orderRepository.insert(order);
        order.setId(orderId);

        // 6. lưu dòng hàng, trừ kho
        for (CartItem item : items) {
            Product product = productRepository.findBySku(item.getSku());
            orderRepository.insertLine(new OrderLine(orderId, item.getSku(), item.getQuantity(), product.getPrice()));
            productRepository.reduceStock(item.getSku(), item.getQuantity());
        }

        // lưu các mã đã dùng
        if (moneyCoupon != null) {
            orderRepository.insertCoupon(orderId, moneyCoupon.getCode(), discount);
        }
        if (shipCoupon != null) {
            orderRepository.insertCoupon(orderId, shipCoupon.getCode(), 0);
        }

        // 7. xoá giỏ, gửi email
        cartRepository.deleteByCustomer(customer);
        // cộng điểm thưởng: mỗi 10.000đ được 1 điểm
        customerRepository.addPoints(customer, total / 10000);

        // thông báo: mỗi việc một try / catch, lỗi không được làm hỏng đơn
        try {
            emailService.sendOrderConfirmation(customer, orderId, total);
        } catch (RuntimeException e) {
            System.err.println("[LOG] gửi email thất bại cho đơn #" + orderId + ": " + e.getMessage());
        }
        try {
            smsService.sendOrderConfirmation(customer, orderId, total);
        } catch (RuntimeException e) {
            System.err.println("[LOG] gửi SMS thất bại cho đơn #" + orderId + ": " + e.getMessage());
        }

        return order;
    }

    // CR11 luật 1
    private void checkShopOpen() {
        if (maintenance) {
            throw new RuntimeException("SHOP_CLOSED");
        }
    }

    // CR11 luật 3
    private void checkNotBlocked(String customer) {
        if (customerRepository.isBlocked(customer)) {
            throw new RuntimeException("CUSTOMER_BLOCKED");
        }
    }

    // CR11 luật 4: xét cả giỏ trước khi xét hết hàng
    private void checkQuantityLimits(List<CartItem> items) {
        for (CartItem item : items) {
            Product product = productRepository.findBySku(item.getSku());
            if (product.getMaxPerOrder() > 0 && item.getQuantity() > product.getMaxPerOrder()) {
                throw new RuntimeException("QUANTITY_LIMIT_EXCEEDED");
            }
        }
    }

    // CR11 luật 7: khách chưa có đơn nào (không tính đơn huỷ) thì không được vượt FIRST_ORDER_MAX_TOTAL
    private void checkFirstOrderLimit(String customer, long total) {
        if (total > FIRST_ORDER_MAX_TOTAL && orderRepository.countActiveByCustomer(customer) == 0) {
            throw new RuntimeException("FIRST_ORDER_LIMIT");
        }
    }

    public void shipOrder(long id) {
        Order order = orderRepository.findById(id);
        if (order == null) {
            throw new RuntimeException("ORDER_NOT_FOUND");
        }
        // CR7: chỉ giao được đơn đã thanh toán
        if (!order.getStatus().equals("PAID")) {
            throw new RuntimeException("INVALID_STATUS");
        }
        orderRepository.updateStatus(id, "SHIPPING");
    }

    public void completeOrder(long id) {
        Order order = orderRepository.findById(id);
        if (order == null) {
            throw new RuntimeException("ORDER_NOT_FOUND");
        }
        // CR7: chỉ hoàn tất được đơn đang giao
        if (!order.getStatus().equals("SHIPPING")) {
            throw new RuntimeException("INVALID_STATUS");
        }
        orderRepository.updateStatus(id, "COMPLETED");
    }

    // CR7: huỷ đơn chưa giao, trả lại mọi thứ checkout đã lấy
    public void cancelOrder(long id) {
        Order order = orderRepository.findById(id);
        if (order == null) {
            throw new RuntimeException("ORDER_NOT_FOUND");
        }
        if (!order.getStatus().equals("PAID")) {
            throw new RuntimeException("INVALID_STATUS");
        }

        // 1. hoàn tiền TRƯỚC mọi thay đổi trong database: lỗi ở đây thì chưa có gì thay đổi
        if (!paymentService.refund(order.getPaymentGateway(), order.getTotal())) {
            throw new RuntimeException("REFUND_FAILED");
        }

        // 2. đổi trạng thái NGAY sau khi hoàn tiền: nếu bước sau lỗi, đơn không còn PAID,
        //    nên không bao giờ bị hoàn tiền lần hai
        orderRepository.updateStatus(id, "CANCELLED");

        // 3. cộng lại kho
        for (OrderLine line : orderRepository.findLines(id)) {
            productRepository.increaseStock(line.getSku(), line.getQuantity());
        }

        // 4. trừ lại đúng số điểm đã cộng lúc checkout
        customerRepository.addPoints(order.getCustomer(), -(order.getTotal() / 10000));

        // 5. thông báo: lỗi chỉ ghi log, giống checkout
        try {
            emailService.sendOrderCancellation(order.getCustomer(), id, order.getTotal());
        } catch (RuntimeException e) {
            System.err.println("[LOG] gửi email huỷ thất bại cho đơn #" + id + ": " + e.getMessage());
        }
        try {
            smsService.sendOrderCancellation(order.getCustomer(), id, order.getTotal());
        } catch (RuntimeException e) {
            System.err.println("[LOG] gửi SMS huỷ thất bại cho đơn #" + id + ": " + e.getMessage());
        }
    }

    public Order getOrder(long id) {
        return orderRepository.findById(id);
    }
}
