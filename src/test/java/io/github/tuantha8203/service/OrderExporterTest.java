package io.github.tuantha8203.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static io.github.tuantha8203.builder.OrderBuilder.anOrder;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OrderExporterTest {

    @Test
    @DisplayName("CSV: tên có xuống dòng thì bọc trong nháy kép, không tách thành hai dòng dữ liệu")
    void csvQuotesLineBreaks() {
        String csv = new CsvExporter().export(List.of(anOrder().by("An\nBinh").build()));

        assertTrue(csv.contains(",\"An\nBinh\","), csv);
    }

    @Test
    @DisplayName("CSV: chưa có đơn thì chỉ có header")
    void csvWithoutOrders() {
        assertEquals("order_id,date,customer,subtotal,discount,shipping,total,status", new CsvExporter().export(List.of()));
    }

    @Test
    @DisplayName("JSON: ký tự xuống dòng trong tên được escape, kết quả vẫn nằm trên một dòng")
    void jsonStaysOnOneLine() {
        String json = new JsonExporter().export(List.of(anOrder().by("An\nBinh").build()));

        assertTrue(json.contains("\"customer\":\"An\\u000aBinh\""), json);
    }
}
