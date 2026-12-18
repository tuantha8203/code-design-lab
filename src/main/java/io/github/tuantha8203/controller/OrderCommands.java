package io.github.tuantha8203.controller;

import io.github.tuantha8203.model.CouponCode;
import io.github.tuantha8203.model.Order;
import io.github.tuantha8203.service.OrderService;

import java.util.List;

// Đặt hàng, và mọi lệnh trên đơn đã đặt
public class OrderCommands implements CommandGroup {

    private final OrderService orderService;

    public OrderCommands(OrderService orderService) {
        this.orderService = orderService;
    }

    @Override
    public String run(String[] parts) {
        if (parts[0].equals("checkout")) {
            String customer = parts[1];
            List<CouponCode> couponCodes = ShopInput.couponCodesFrom(parts, 2);
            Order order = orderService.checkout(customer, couponCodes);
            return "OK order " + order.id() + " total=" + order.price().total().amount();
        }
        if (parts[0].equals("order") && parts[1].equals("show")) {
            long id = Long.parseLong(parts[2]);
            Order order = orderService.getOrder(id);
            return "order " + order.id() + " " + order.customer() + " " + order.status() + " total=" + order.price().total().amount();
        }
        if (parts[0].equals("order") && parts[1].equals("ship")) {
            long id = Long.parseLong(parts[2]);
            orderService.shipOrder(id);
            return "OK order " + id + " SHIPPING";
        }
        if (parts[0].equals("order") && parts[1].equals("complete")) {
            long id = Long.parseLong(parts[2]);
            orderService.completeOrder(id);
            return "OK order " + id + " COMPLETED";
        }
        if (parts[0].equals("order") && parts[1].equals("cancel")) {
            long id = Long.parseLong(parts[2]);
            orderService.cancelOrder(id);
            return "OK order " + id + " CANCELLED";
        }
        return UNKNOWN_COMMAND;
    }
}
