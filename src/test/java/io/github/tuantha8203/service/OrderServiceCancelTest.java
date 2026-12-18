package io.github.tuantha8203.service;

import io.github.tuantha8203.fake.InMemoryCartRepository;
import io.github.tuantha8203.fake.InMemoryCouponRepository;
import io.github.tuantha8203.fake.InMemoryFlashSaleRepository;
import io.github.tuantha8203.fake.InMemoryOrderRepository;
import io.github.tuantha8203.fake.InMemoryProductRepository;
import io.github.tuantha8203.fake.RecordingPaymentGateway;
import io.github.tuantha8203.fake.RecordingRefund;
import io.github.tuantha8203.model.ErrorCode;
import io.github.tuantha8203.model.Money;
import io.github.tuantha8203.model.Order;
import io.github.tuantha8203.model.OrderStatus;
import io.github.tuantha8203.model.Product;
import io.github.tuantha8203.model.Quantity;
import io.github.tuantha8203.model.ShopException;
import io.github.tuantha8203.service.checkout.CheckoutRules;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

// Hủy đơn làm nhiều việc, và thứ tự của chúng quyết định hỏng giữa chừng thì mất gì (CR7)
class OrderServiceCancelTest {

    private boolean stockUpdateFails = false;
    private final InMemoryProductRepository products = new InMemoryProductRepository() {
        @Override
        public void increaseStock(String sku, int quantity) {
            if (stockUpdateFails) {
                throw new IllegalStateException("mất kết nối database");
            }
            super.increaseStock(sku, quantity);
        }
    };
    private final InMemoryCartRepository carts = new InMemoryCartRepository();
    private final InMemoryOrderRepository orders = new InMemoryOrderRepository();
    private final RecordingRefund refund = new RecordingRefund("test");
    private final PaymentService payment = new PaymentService(List.of(new RecordingPaymentGateway("test")), List.of(refund));
    private final List<OrderEvent> published = new ArrayList<>();
    private final OrderEvents events = new OrderEvents(List.of(published::add));
    private final OrderService orderService = new OrderService(orders, carts, products, new CartLines(products, new InMemoryFlashSaleRepository(), Clock.systemUTC()), new CheckoutRules(List.of(), List.of()),
            new PricingService(new InMemoryCouponRepository(), orders, Clock.systemUTC()), payment, events, Clock.systemUTC());

    @BeforeEach
    void buyTwoShirts() {
        products.insert(new Product("SKU1", "Ao-thun", new Money(150000), 10));
        carts.addQuantity("alice", "SKU1", new Quantity(2));
        orderService.checkout("alice", List.of());
        published.clear();
    }

    private void assertOrderAndStock(OrderStatus status, int stock) {
        assertEquals(status, orders.findById(1).orElseThrow().status());
        assertEquals(stock, products.findBySku("SKU1").orElseThrow().getStock());
    }

    @Test
    @DisplayName("Thành công: hoàn đủ tiền, đổi trạng thái, cộng lại kho, báo cho khách")
    void success() {
        orderService.cancelOrder(1);

        assertEquals(List.of(new RecordingRefund.Call("REFUND-1", new Money(330000))), refund.calls);
        assertOrderAndStock(OrderStatus.CANCELLED, 10);
        Order cancelled = orders.findById(1).orElseThrow();
        assertEquals(List.of(new OrderEvent.OrderCancelled(cancelled)), published);
    }

    @Test
    @DisplayName("Hoàn tiền thất bại: không có gì thay đổi, không báo cho khách")
    void refundFails() {
        refund.willAnswer(PaymentResult.DECLINED);

        assertEquals(ErrorCode.REFUND_FAILED, assertThrows(ShopException.class, () -> orderService.cancelOrder(1)).code());

        assertOrderAndStock(OrderStatus.PAID, 8);
        assertEquals(List.of(), published);
    }

    @Test
    @DisplayName("Hỏng khi cộng kho: đơn đã CANCELLED, nên hủy lại không hoàn tiền lần hai")
    void stockFailsAfterRefund() {
        stockUpdateFails = true;
        assertThrows(IllegalStateException.class, () -> orderService.cancelOrder(1));
        assertOrderAndStock(OrderStatus.CANCELLED, 8);

        assertEquals(ErrorCode.INVALID_STATUS, assertThrows(ShopException.class, () -> orderService.cancelOrder(1)).code());
        assertEquals(1, refund.calls.size());
    }
}
