package io.github.tuantha8203.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class QuantityTest {

    @Test
    @DisplayName("Số lượng 0 bị từ chối")
    void zeroIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new Quantity(0));
    }

    @Test
    @DisplayName("Số lượng âm bị từ chối")
    void negativeIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new Quantity(-5));
    }

    @Test
    @DisplayName("1 là số lượng nhỏ nhất hợp lệ")
    void oneIsAllowed() {
        assertEquals(1, new Quantity(1).value());
    }

    @Test
    @DisplayName("Hai Quantity cùng giá trị thì bằng nhau")
    void sameValueIsEqual() {
        assertEquals(new Quantity(3), new Quantity(3));
    }

    @Test
    @DisplayName("Cộng trả về Quantity mới, không đổi Quantity cũ")
    void plusReturnsNewQuantity() {
        Quantity inCart = new Quantity(2);

        Quantity sum = inCart.plus(new Quantity(3));

        assertEquals(new Quantity(5), sum);
        assertEquals(new Quantity(2), inCart);
    }
}
