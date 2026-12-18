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
    private final OrderEvents events;
    private final Clock clock;

    public OrderService(OrderRepository orderRepository, CartRepository cartRepository, ProductRepository productRepository, CheckoutRules checkoutRules, PricingService pricingService, PaymentService paymentService, OrderEvents events, Clock clock) {
        this.orderRepository = orderRepository;
        this.cartRepository = cartRepository;
        this.productRepository = productRepository;
        this.checkoutRules = checkoutRules;
        this.pricingService = pricingService;
        this.paymentService = paymentService;
        this.events = events;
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
        Order order = new Order(0, customer, OrderStatus.PAID, pricedCart.coupons(), paymentService.selectedGateway(), shippingMethod, price, LocalDate.now(clock), lines);
        Order savedOrder = order.withId(orderRepository.insert(order));

        // 6. lưu mã đã dùng, dòng hàng, trừ kho
        for (AppliedCoupon coupon : savedOrder.coupons()) {
            orderRepository.insertCoupon(savedOrder.id(), coupon);
        }
        for (OrderLine line : savedOrder.lines()) {
            orderRepository.insertLine(savedOrder.id(), line);
            productRepository.reduceStock(line.sku(), line.quantity().value());
        }

        // 7. xoá giỏ, rồi báo cho những việc phụ: điểm thưởng, email... Danh sách nằm ở Main
        cartRepository.clear(customer);
        events.publish(new OrderEvent.OrderPlaced(savedOrder));

        return savedOrder;
    }

    public void shipOrder(long id) {
        orderRepository.updateStatus(id, getOrder(id).status().moveTo(OrderStatus.SHIPPING));
    }

    public void completeOrder(long id) {
        orderRepository.updateStatus(id, getOrder(id).status().moveTo(OrderStatus.COMPLETED));
    }

    /*
     * Trả lại những gì checkout đã lấy. Thêm một việc vào checkout thì xem lại ở đây; việc phụ thì làm OrderEventListener.
     * Chưa có transaction, nên thứ tự là có chủ ý: hoàn tiền trước, để thất bại thì chưa có gì đổi; đổi trạng thái ngay sau
     * đó, để bước sau có hỏng thì cũng không hoàn tiền lần hai.
     */
    public void cancelOrder(long id) {
        Order order = getOrder(id);
        Order cancelled = order.withStatus(order.status().moveTo(OrderStatus.CANCELLED));
        Money total = order.price().total();

        // Mã cố định theo đơn, để gọi lại thì cổng nhận ra là lần hoàn tiền cũ
        paymentService.refund(order.paymentGateway(), "REFUND-" + id, total);
        orderRepository.updateStatus(id, cancelled.status());
        for (OrderLine line : order.lines()) {
            productRepository.increaseStock(line.sku(), line.quantity().value());
        }
        events.publish(new OrderEvent.OrderCancelled(cancelled));
    }

    public Order getOrder(long id) {
        return orderRepository.findById(id).orElseThrow(() -> new ShopException(ErrorCode.ORDER_NOT_FOUND));
    }

    private Product findProduct(String sku) {
        return productRepository.findBySku(sku).orElseThrow(() -> new ShopException(ErrorCode.PRODUCT_NOT_FOUND));
    }
}
