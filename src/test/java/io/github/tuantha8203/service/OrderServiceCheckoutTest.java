package io.github.tuantha8203.service;

import io.github.tuantha8203.fake.InMemoryCartRepository;
import io.github.tuantha8203.fake.InMemoryCouponRepository;
import io.github.tuantha8203.fake.InMemoryFlashSaleRepository;
import io.github.tuantha8203.fake.InMemoryOrderRepository;
import io.github.tuantha8203.fake.InMemoryProductRepository;
import io.github.tuantha8203.fake.RecordingPaymentGateway;
import io.github.tuantha8203.model.ErrorCode;
import io.github.tuantha8203.model.ExpressShipping;
import io.github.tuantha8203.model.Money;
import io.github.tuantha8203.model.Order;
import io.github.tuantha8203.model.OrderLine;
import io.github.tuantha8203.model.Product;
import io.github.tuantha8203.model.Quantity;
import io.github.tuantha8203.model.ShopException;
import io.github.tuantha8203.model.StandardShipping;
import io.github.tuantha8203.service.checkout.CartNotEmptyRule;
import io.github.tuantha8203.service.checkout.CheckoutRequest;
import io.github.tuantha8203.service.checkout.CheckoutRule;
import io.github.tuantha8203.service.checkout.CheckoutRules;
import io.github.tuantha8203.service.checkout.InStockRule;
import io.github.tuantha8203.service.checkout.PricedCheckout;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

// Unit test cho checkout (CR4). Không cần database
class OrderServiceCheckoutTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 6, 15);
    private static final Clock CLOCK = Clock.fixed(TODAY.atStartOfDay(ZoneOffset.UTC).toInstant(), ZoneOffset.UTC);

    private final InMemoryProductRepository products = new InMemoryProductRepository();
    private final InMemoryCartRepository carts = new InMemoryCartRepository();
    private final InMemoryOrderRepository orders = new InMemoryOrderRepository();
    private final RecordingPaymentGateway gateway = new RecordingPaymentGateway("test");
    private final PaymentService payment = new PaymentService(List.of(gateway), List.of());
    private final List<OrderEvent> published = new ArrayList<>();
    private final OrderEvents events = new OrderEvents(List.of(published::add));
    private final PricingService pricing = new PricingService(new InMemoryCouponRepository(), orders, CLOCK);
    private final CheckoutRules rules = new CheckoutRules(List.of(new CartNotEmptyRule(), new InStockRule(products)), List.of());
    private final OrderService orderService = new OrderService(orders, carts, products, new CartLines(products, new InMemoryFlashSaleRepository(), CLOCK), rules, pricing, payment, events, CLOCK);

    @BeforeEach
    void setUp() {
        products.insert(new Product("SKU1", "Ao-thun", new Money(150000), 10));
    }

    private void assertCheckoutFails(ErrorCode expected) {
        assertEquals(expected, assertThrows(ShopException.class, () -> orderService.checkout("alice", List.of())).code());
    }

    @Test
    @DisplayName("Thành công: lưu đơn, trừ kho, xóa giỏ, gửi đúng một thông báo")
    void success() {
        carts.addQuantity("alice", "SKU1", new Quantity(2));

        Order order = orderService.checkout("alice", List.of());

        assertEquals(1, order.id());
        assertEquals(new Money(330000), order.price().total());
        assertEquals(List.of(new Money(330000)), gateway.charged);
        assertEquals(TODAY, order.createdOn());
        assertEquals(List.of(new OrderLine("SKU1", new Quantity(2), new Money(150000))), order.lines());
        assertEquals(order, orders.findById(1).orElseThrow());
        assertEquals(8, products.findBySku("SKU1").orElseThrow().getStock());
        assertEquals(List.of(), carts.findByCustomer("alice"));
        assertEquals(List.of(new OrderEvent.OrderPlaced(order)), published);
    }

    @Test
    @DisplayName("Thanh toán thất bại: không có gì thay đổi, không gửi thông báo")
    void paymentFailed() {
        carts.addQuantity("alice", "SKU1", new Quantity(2));
        gateway.willAnswer(PaymentResult.DECLINED);

        assertCheckoutFails(ErrorCode.PAYMENT_FAILED);

        assertEquals(List.of(), orders.findAll());
        assertEquals(10, products.findBySku("SKU1").orElseThrow().getStock());
        assertEquals(1, carts.findByCustomer("alice").size());
        assertEquals(List.of(), published);
    }

    @Test
    @DisplayName("Luật nào chặn lại, trước hay sau khi tính giá, thì cũng không gọi thanh toán và không tạo đơn")
    void blockedCheckoutDoesNotCallPayment() {
        carts.addQuantity("alice", "SKU1", new Quantity(1));
        CheckoutRule<CheckoutRequest> blockBefore = request -> {
            throw new ShopException(ErrorCode.CUSTOMER_BLOCKED);
        };
        CheckoutRule<PricedCheckout> blockAfter = request -> {
            throw new ShopException(ErrorCode.FIRST_ORDER_LIMIT);
        };

        for (CheckoutRules blocking : List.of(new CheckoutRules(List.of(blockBefore), List.of()), new CheckoutRules(List.of(), List.of(blockAfter)))) {
            OrderService blocked = new OrderService(orders, carts, products, new CartLines(products, new InMemoryFlashSaleRepository(), CLOCK), blocking, pricing, payment, events, CLOCK);
            assertThrows(ShopException.class, () -> blocked.checkout("alice", List.of()));
        }

        assertEquals(List.of(), gateway.charged);
        assertEquals(List.of(), orders.findAll());
        assertEquals(1, carts.findByCustomer("alice").size());
    }

    @Test
    @DisplayName("Đơn nhớ cách giao, còn giỏ về lại mặc định")
    void orderKeepsShippingMethod() {
        carts.addQuantity("alice", "SKU1", new Quantity(2));
        carts.setShippingMethod("alice", new ExpressShipping());

        orderService.checkout("alice", List.of());

        Order saved = orders.findById(1).orElseThrow();
        assertEquals(new ExpressShipping(), saved.shippingMethod());
        assertEquals(new Money(350000), saved.price().total());
        assertEquals(new StandardShipping(), carts.findShippingMethod("alice"));
    }

    @Test
    @DisplayName("Giỏ rỗng")
    void emptyCart() {
        assertCheckoutFails(ErrorCode.CART_EMPTY);
    }

    @Test
    @DisplayName("Hết hàng sau khi đã bỏ vào giỏ")
    void outOfStock() {
        carts.addQuantity("alice", "SKU1", new Quantity(2));
        products.reduceStock("SKU1", 9);

        assertCheckoutFails(ErrorCode.OUT_OF_STOCK);
        assertEquals(List.of(), orders.findAll());
    }
}
