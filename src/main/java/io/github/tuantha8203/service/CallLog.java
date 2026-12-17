package io.github.tuantha8203.service;

import java.util.ArrayList;
import java.util.List;

// CR8: nhật ký mọi lần gọi ra ngoài (cổng thanh toán, email, SMS)
public class CallLog {

    private final List<String> lines = new ArrayList<>();

    public void add(String line) {
        lines.add(line);
    }

    // chưa có dòng nào thì trả về chuỗi rỗng
    public String show() {
        return String.join("\n", lines);
    }
}