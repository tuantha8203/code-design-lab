-- Mỗi sản phẩm trong một đợt flash sale là một dòng. Giờ tính theo giờ của máy chủ
CREATE TABLE flash_sales (
    id        BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    sku       TEXT      NOT NULL REFERENCES products (sku),
    percent   INT       NOT NULL,
    starts_at TIMESTAMP NOT NULL,
    ends_at   TIMESTAMP NOT NULL
);
