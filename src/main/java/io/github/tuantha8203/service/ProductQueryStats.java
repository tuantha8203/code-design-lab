package io.github.tuantha8203.service;

// Số lần đọc bảng products, để đội vận hành xem cache có tác dụng không
public class ProductQueryStats {

    private int count = 0;

    public void increment() {
        count++;
    }

    public void reset() {
        count = 0;
    }

    public int count() {
        return count;
    }
}
