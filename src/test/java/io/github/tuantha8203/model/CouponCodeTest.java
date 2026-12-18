package io.github.tuantha8203.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CouponCodeTest {

    @Test
    @DisplayName("null bị từ chối")
    void nullIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new CouponCode(null));
    }

    @Test
    @DisplayName("Chuỗi rỗng hoặc toàn dấu cách bị từ chối")
    void blankIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new CouponCode(""));
        assertThrows(IllegalArgumentException.class, () -> new CouponCode("   "));
    }

    @Test
    @DisplayName("Hai mã cùng chuỗi thì bằng nhau")
    void sameValueIsEqual() {
        assertEquals(new CouponCode("SALE10"), new CouponCode("SALE10"));
    }

    @Test
    @DisplayName("Phân biệt chữ hoa chữ thường")
    void caseMatters() {
        assertNotEquals(new CouponCode("SALE10"), new CouponCode("sale10"));
    }
}
