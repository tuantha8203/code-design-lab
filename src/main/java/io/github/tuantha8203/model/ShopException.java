package io.github.tuantha8203.model;

// Lỗi nghiệp vụ: lường trước được, khách cần biết lý do. Lỗi hạ tầng dùng RepositoryException
public class ShopException extends RuntimeException {

    private final ErrorCode code;

    public ShopException(ErrorCode code) {
        super(code.name());
        this.code = code;
    }

    public ErrorCode code() {
        return code;
    }
}
