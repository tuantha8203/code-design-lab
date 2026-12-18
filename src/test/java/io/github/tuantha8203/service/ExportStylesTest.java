package io.github.tuantha8203.service;

import io.github.tuantha8203.model.Order;
import io.github.tuantha8203.util.Json;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static io.github.tuantha8203.builder.OrderBuilder.anOrder;
import static org.junit.jupiter.api.Assertions.assertEquals;

/*
 * P12: ba cách viết phần xuất đơn hàng. Cách viết một đơn (csvRow, jsonRow) giống hệt nhau ở cả ba, và được rút gọn còn ba cột,
 * để chỉ còn thấy khác nhau ở chỗ cái khung nằm đâu. Code thật chọn cách 3 (OrderExporter).
 */
class ExportStylesTest {

    private static final String CSV_HEADER = "order_id,customer,total";

    private static String csvRow(Order order) {
        return order.id() + "," + order.customer() + "," + order.price().total().amount();
    }

    private static String jsonRow(Order order) {
        return "{\"id\":" + order.id() + ",\"customer\":" + Json.quote(order.customer()) + ",\"total\":" + order.price().total().amount() + "}";
    }

    // ===== CÁCH 1: TEMPLATE METHOD. Khung ở lớp cha, lớp con điền các bước =====

    abstract static class TemplateExporter {

        final String export(List<Order> orders) {
            StringBuilder sb = new StringBuilder(header());
            for (int i = 0; i < orders.size(); i++) {
                sb.append(beforeRow(i)).append(row(orders.get(i)));
            }
            return sb.append(footer()).toString();
        }

        abstract String header();

        // Không gọi là separator() được: CSV cần "\n" trước cả dòng đầu, JSON thì không có gì trước phần tử đầu
        abstract String beforeRow(int index);

        abstract String row(Order order);

        abstract String footer();
    }

    static class TemplateCsv extends TemplateExporter {

        @Override
        String header() {
            return CSV_HEADER;
        }

        @Override
        String beforeRow(int index) {
            return "\n";
        }

        @Override
        String row(Order order) {
            return csvRow(order);
        }

        @Override
        String footer() {
            return "";
        }
    }

    static class TemplateJson extends TemplateExporter {

        @Override
        String header() {
            return "[";
        }

        @Override
        String beforeRow(int index) {
            return index == 0 ? "" : ",";
        }

        @Override
        String row(Order order) {
            return jsonRow(order);
        }

        @Override
        String footer() {
            return "]";
        }
    }

    // ===== CÁCH 2: COMPOSITION. Khung là một class, nhận object định dạng =====

    interface Format {

        String header();

        String beforeRow(int index);

        String row(Order order);

        String footer();
    }

    record FramedExporter(Format format) {

        String export(List<Order> orders) {
            StringBuilder sb = new StringBuilder(format.header());
            for (int i = 0; i < orders.size(); i++) {
                sb.append(format.beforeRow(i)).append(format.row(orders.get(i)));
            }
            return sb.append(format.footer()).toString();
        }
    }

    static class CsvFormat implements Format {

        @Override
        public String header() {
            return CSV_HEADER;
        }

        @Override
        public String beforeRow(int index) {
            return "\n";
        }

        @Override
        public String row(Order order) {
            return csvRow(order);
        }

        @Override
        public String footer() {
            return "";
        }
    }

    static class JsonFormat implements Format {

        @Override
        public String header() {
            return "[";
        }

        @Override
        public String beforeRow(int index) {
            return index == 0 ? "" : ",";
        }

        @Override
        public String row(Order order) {
            return jsonRow(order);
        }

        @Override
        public String footer() {
            return "]";
        }
    }

    // ===== CÁCH 3: INTERFACE MỘT HÀM. Không có khung chung, mỗi định dạng tự nối bằng joining =====

    interface Exporter {

        String export(List<Order> orders);
    }

    static class CsvExporter implements Exporter {

        // Header là một dòng như mọi dòng khác, nên lúc chưa có đơn cũng không cần xử lý riêng
        @Override
        public String export(List<Order> orders) {
            return Stream.concat(Stream.of(CSV_HEADER), orders.stream().map(ExportStylesTest::csvRow)).collect(Collectors.joining("\n"));
        }
    }

    static class JsonExporter implements Exporter {

        @Override
        public String export(List<Order> orders) {
            return orders.stream().map(ExportStylesTest::jsonRow).collect(Collectors.joining(",", "[", "]"));
        }
    }

    // ===== CẢ BA PHẢI CHO CÙNG KẾT QUẢ =====

    private static final Order ALICE = anOrder().by("alice").build().withId(1);
    private static final Order BOB = anOrder().by("b\"ob").build().withId(2);

    private static void assertAllCsv(String expected, Order... orders) {
        List<Order> list = List.of(orders);
        assertEquals(expected, new TemplateCsv().export(list));
        assertEquals(expected, new FramedExporter(new CsvFormat()).export(list));
        assertEquals(expected, new CsvExporter().export(list));
    }

    private static void assertAllJson(String expected, Order... orders) {
        List<Order> list = List.of(orders);
        assertEquals(expected, new TemplateJson().export(list));
        assertEquals(expected, new FramedExporter(new JsonFormat()).export(list));
        assertEquals(expected, new JsonExporter().export(list));
    }

    @Test
    @DisplayName("Chưa có đơn: CSV chỉ có header, không có xuống dòng ở cuối; JSON là []")
    void noOrders() {
        assertAllCsv("order_id,customer,total");
        assertAllJson("[]");
    }

    @Test
    @DisplayName("Một đơn và hai đơn")
    void someOrders() {
        assertAllCsv("order_id,customer,total\n" + csvRow(ALICE), ALICE);
        assertAllCsv("order_id,customer,total\n" + csvRow(ALICE) + "\n" + csvRow(BOB), ALICE, BOB);
        assertAllJson("[" + jsonRow(ALICE) + "]", ALICE);
        assertAllJson("[" + jsonRow(ALICE) + "," + jsonRow(BOB) + "]", ALICE, BOB);
    }

    @Test
    @DisplayName("Composition đổi định dạng lúc đang chạy được: cùng một class khung, đưa object khác vào")
    void compositionCanSwitchFormat() {
        List<String> results = Stream.of(new CsvFormat(), new JsonFormat())
                .map(format -> new FramedExporter(format).export(List.of()))
                .toList();

        assertEquals(List.of(CSV_HEADER, "[]"), results);
    }
}
