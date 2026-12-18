package io.github.tuantha8203.infra;

// Đếm xem đây là lần thứ mấy gọi với cùng một mã. Đổi mã thì đếm lại từ 1
final class AttemptCounter {

    private String lastRef;
    private int attempt;

    int next(String ref) {
        attempt = ref.equals(lastRef) ? attempt + 1 : 1;
        lastRef = ref;
        return attempt;
    }
}
