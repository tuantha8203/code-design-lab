package io.github.tuantha8203.repository;

// Lỗi hạ tầng khi đọc hoặc lưu dữ liệu. Chi tiết chỉ để ghi log, không cho khách xem
public class RepositoryException extends RuntimeException {

    public RepositoryException(Throwable cause) {
        super(cause);
    }
}
