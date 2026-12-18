package io.github.tuantha8203.service;

import io.github.tuantha8203.model.Order;
import io.github.tuantha8203.model.OrderLine;
import io.github.tuantha8203.util.Json;

import java.util.List;
import java.util.function.Function;
import java.util.stream.Collectors;

// Mảng JSON trên một dòng. Thứ tự các key là một phần của yêu cầu
public class JsonExporter implements OrderExporter {

    @Override
    public String export(List<Order> orders) {
        return array(orders, JsonExporter::order);
    }

    private static String order(Order order) {
        return "{\"id\":" + order.id()
                + ",\"date\":" + Json.quote(order.createdOn().toString())
                + ",\"customer\":" + Json.quote(order.customer())
                + ",\"status\":" + Json.quote(order.status().name())
                + ",\"subtotal\":" + order.price().subtotal().amount()
                + ",\"discount\":" + order.price().discount().amount()
                + ",\"shipping\":" + order.price().shipping().amount()
                + ",\"shippingMethod\":" + Json.quote(order.shippingMethod().name())
                + ",\"total\":" + order.price().total().amount()
                + ",\"paymentGateway\":" + Json.quote(order.paymentGateway())
                + ",\"coupons\":" + array(order.coupons(), coupon -> Json.quote(coupon.code().value()))
                + ",\"lines\":" + array(order.lines(), JsonExporter::line) + "}";
    }

    private static String line(OrderLine line) {
        return "{\"sku\":" + Json.quote(line.sku()) + ",\"quantity\":" + line.quantity().value()
                + ",\"unitPrice\":" + line.unitPrice().amount() + "}";
    }

    private static <T> String array(List<T> items, Function<T, String> toJson) {
        return items.stream().map(toJson).collect(Collectors.joining(",", "[", "]"));
    }
}
