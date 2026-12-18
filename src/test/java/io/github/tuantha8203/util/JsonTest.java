package io.github.tuantha8203.util;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class JsonTest {

    @Test
    @DisplayName("Viết chuỗi: escape dấu nháy, dấu chéo ngược và ký tự điều khiển")
    void quote() {
        assertEquals("\"Shop \\\"Hoa Mai\\\" \\\\ \\u000a\"", Json.quote("Shop \"Hoa Mai\" \\ \n"));
    }

    @Test
    @DisplayName("Đọc object phẳng: chuỗi, số nguyên, mảng chuỗi")
    void parseObject() {
        assertEquals(Map.of("sku", "A]\"\n\u00e1", "quantity", -2L, "coupons", List.of("X", "Y"), "none", List.of()),
                Json.parseObject(" { \"sku\" : \"A]\\\"\\n\\u00e1\", \"quantity\":-2, \"coupons\":[\"X\" , \"Y\"], \"none\":[] } "));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "{", "[]", "{} x", "{\"a\"}", "{\"a\":1,}", "{\"a\":1.5}", "{\"a\":\"x}", "{\"a\":\"\\u12\"}",
            "{\"a\":99999999999999999999}", "{\"a\":{}}", "{\"a\":[1]}", "{\"a\":[\"x\",]}"})
    @DisplayName("Sai cú pháp hoặc kiểu chưa hỗ trợ thì báo lỗi, không đoán")
    void rejects(String text) {
        assertThrows(IllegalArgumentException.class, () -> Json.parseObject(text));
    }
}
