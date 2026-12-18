package io.github.tuantha8203.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MoneyTest {

    @Test
    @DisplayName("Không tạo được tiền âm")
    void negativeAmountIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new Money(-1));
    }

    @Test
    @DisplayName("0 đồng là hợp lệ")
    void zeroIsAllowed() {
        assertEquals(0, new Money(0).amount());
    }

    @Test
    @DisplayName("Hai Money cùng số tiền thì bằng nhau")
    void sameAmountIsEqual() {
        assertEquals(new Money(5000), new Money(5000));
    }

    @Test
    @DisplayName("Cộng trả về Money mới, không đổi Money cũ")
    void plusReturnsNewMoney() {
        Money price = new Money(5000);

        Money sum = price.plus(new Money(2000));

        assertEquals(new Money(7000), sum);
        assertEquals(new Money(5000), price);
    }

    @Test
    @DisplayName("Trừ ra đúng số tiền còn lại")
    void minusSubtracts() {
        assertEquals(new Money(3000), new Money(5000).minus(new Money(2000)));
    }

    @Test
    @DisplayName("Trừ ra số âm thì báo lỗi")
    void minusBelowZeroIsRejected() {
        Money small = new Money(5000);
        Money big = new Money(7000);

        assertThrows(IllegalArgumentException.class, () -> small.minus(big));
    }

    @Test
    @DisplayName("Nhân với số lượng")
    void timesMultiplies() {
        assertEquals(new Money(450000), new Money(150000).times(3));
    }

    @Test
    @DisplayName("Lấy phần trăm, làm tròn xuống")
    void percentRoundsDown() {
        assertEquals(new Money(29999), new Money(299997).percent(10));
    }

    @Test
    @DisplayName("So sánh nhỏ hơn, bằng nhau thì không tính là nhỏ hơn")
    void isLessThanComparesAmounts() {
        Money small = new Money(5000);
        Money big = new Money(7000);

        assertTrue(small.isLessThan(big));
        assertFalse(big.isLessThan(small));
        assertFalse(small.isLessThan(new Money(5000)));
    }

    @Test
    @DisplayName("min trả về số nhỏ hơn, dù đứng bên nào")
    void minReturnsSmallerAmount() {
        Money small = new Money(5000);
        Money big = new Money(7000);

        assertEquals(small, small.min(big));
        assertEquals(small, big.min(small));
    }
}
