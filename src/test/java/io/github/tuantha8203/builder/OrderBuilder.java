package io.github.tuantha8203.builder;

import io.github.tuantha8203.model.CouponCode;
import io.github.tuantha8203.model.Money;
import io.github.tuantha8203.model.Order;
import io.github.tuantha8203.model.OrderLine;
import io.github.tuantha8203.model.PriceBreakdown;
import io.github.tuantha8203.model.Quantity;

import java.time.LocalDate;
import java.util.List;

// Mặc định: đơn chưa lưu của alice, đã thanh toán, 1 x SKU1 giá 150.000, không dùng mã.
// Tiền được tính từ dòng hàng, nên luôn khớp nhau
public class OrderBuilder {

    private String customer = "alice";
    private CouponCode couponCode = null;
    private List<OrderLine> lines = List.of(new OrderLine("SKU1", new Quantity(1), new Money(150000)));

    public static OrderBuilder anOrder() {
        return new OrderBuilder();
    }

    public OrderBuilder by(String customer) {
        this.customer = customer;
        return this;
    }

    public OrderBuilder withCoupon(CouponCode couponCode) {
        this.couponCode = couponCode;
        return this;
    }

    // Cố ý không chép list: OrderTest cần biết chính Order có tự chép hay không
    public OrderBuilder withLines(List<OrderLine> lines) {
        this.lines = lines;
        return this;
    }

    public Order build() {
        Money subtotal = new Money(0);
        for (OrderLine line : lines) {
            subtotal = subtotal.plus(line.unitPrice().times(line.quantity().value()));
        }
        PriceBreakdown price = new PriceBreakdown(subtotal, new Money(0), new Money(30000));
        return new Order(0, customer, "PAID", couponCode, price.subtotal(), price.discount(), price.shipping(), price.total(), LocalDate.of(2026, 6, 15), lines);
    }
}
