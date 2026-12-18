package io.github.tuantha8203.service;

import io.github.tuantha8203.fake.InMemoryFlashSaleRepository;
import io.github.tuantha8203.fake.InMemoryProductRepository;
import io.github.tuantha8203.model.CartItem;
import io.github.tuantha8203.model.FlashSale;
import io.github.tuantha8203.model.Money;
import io.github.tuantha8203.model.OrderLine;
import io.github.tuantha8203.model.PriceCut;
import io.github.tuantha8203.model.Product;
import io.github.tuantha8203.model.Quantity;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

// Giá bán của từng dòng theo giờ, với flash sale 30% từ 20:00 tới 22:00
class CartLinesTest {

    private static final LocalDateTime FROM = LocalDateTime.parse("2026-12-20T20:00");
    private static final LocalDateTime TO = LocalDateTime.parse("2026-12-20T22:00");

    private final InMemoryProductRepository products = new InMemoryProductRepository();
    private final InMemoryFlashSaleRepository flashSales = new InMemoryFlashSaleRepository();

    @BeforeEach
    void setUp() {
        products.insert(new Product("SKU1", "Ao", new Money(100000), 10));
        products.insert(new Product("SKU2", "Quan", new Money(100000), 10));
        PriceCut cut = new PriceCut(30);
        flashSales.insertAll(List.of(new FlashSale("SKU1", cut, FROM, TO), new FlashSale("SKU2", cut, FROM, TO)));
    }

    private List<Long> pricesWith(Clock clock) {
        List<CartItem> items = List.of(new CartItem("alice", "SKU1", new Quantity(1)), new CartItem("alice", "SKU2", new Quantity(1)));
        return new CartLines(products, flashSales, clock).of(items).stream().map(OrderLine::unitPrice).map(Money::amount).toList();
    }

    @ParameterizedTest
    @CsvSource({"19:59:59, 100000", "20:00:00, 70000", "21:59:59, 70000", "22:00:00, 100000"})
    @DisplayName("Đúng giờ bắt đầu là có giảm, đúng giờ kết thúc là hết")
    void exactBoundaries(String time, long expected) {
        Clock clock = Clock.fixed(Instant.parse("2026-12-20T" + time + "Z"), ZoneOffset.UTC);

        assertEquals(List.of(expected, expected), pricesWith(clock));
    }

    @Test
    @DisplayName("Giỏ tính đúng lúc hết giờ thì mọi dòng vẫn theo cùng một thời điểm")
    void oneMomentForTheWholeCart() {
        assertEquals(List.of(70000L, 70000L), pricesWith(new TickingClock(Instant.parse("2026-12-20T21:59:59Z"))));
    }

    // Mỗi lần được hỏi là trôi qua một giây
    private static class TickingClock extends Clock {

        private Instant now;

        TickingClock(Instant start) {
            this.now = start;
        }

        @Override
        public Instant instant() {
            Instant result = now;
            now = now.plusSeconds(1);
            return result;
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }
    }
}
