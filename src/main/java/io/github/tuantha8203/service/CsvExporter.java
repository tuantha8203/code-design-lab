package io.github.tuantha8203.service;

import io.github.tuantha8203.model.Order;

import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public class CsvExporter implements OrderExporter {

    // Cột mới luôn thêm vào cuối, để phần mềm đang đọc theo vị trí cột không bị lệch
    private static final String HEADER = "order_id,date,customer,subtotal,discount,shipping,total,status";

    @Override
    public String export(List<Order> orders) {
        return Stream.concat(Stream.of(HEADER), orders.stream().map(CsvExporter::row)).collect(Collectors.joining("\n"));
    }

    private static String row(Order order) {
        return order.id() + "," + order.createdOn() + "," + cell(order.customer())
                + "," + order.price().subtotal().amount() + "," + order.price().discount().amount()
                + "," + order.price().shipping().amount() + "," + order.price().total().amount()
                + "," + order.status();
    }

    // x,y → "x,y"    a"b → "a""b"
    private static String cell(String value) {
        boolean needsQuotes = value.contains(",") || value.contains("\"") || value.contains("\n") || value.contains("\r");
        return needsQuotes ? "\"" + value.replace("\"", "\"\"") + "\"" : value;
    }
}
