package io.github.tuantha8203.model;

public record Money(long amount) {

    public Money {
        if (amount < 0) {
            throw new IllegalArgumentException("Tiền không được âm: " + amount);
        }
    }

    public Money plus(Money other) {
        return new Money(amount + other.amount);
    }

    // Kết quả âm thì constructor ném lỗi
    public Money minus(Money other) {
        return new Money(amount - other.amount);
    }

    // Lấy phần trăm, làm tròn xuống. Ví dụ 10% của 299997 là 29999
    public Money percent(long percent) {
        return new Money(amount * percent / 100);
    }

    public boolean isLessThan(Money other) {
        return amount < other.amount;
    }

    public Money times(int quantity) {
        return new Money(amount * quantity);
    }

    // Trả về số tiền nhỏ hơn, dùng để chặn trần tiền giảm
    public Money min(Money other) {
        return amount <= other.amount ? this : other;
    }
}
