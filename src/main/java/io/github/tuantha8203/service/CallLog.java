package io.github.tuantha8203.service;

import java.util.ArrayList;
import java.util.List;

// Nhật ký các lần gọi ra ngoài, để đội vận hành xem. Chỉ giữ trong bộ nhớ
public class CallLog {

    private final List<String> lines = new ArrayList<>();

    public void add(String line) {
        lines.add(line);
    }

    public String show() {
        return String.join("\n", lines);
    }
}
