-- Chỉ có dòng khi khách từng bị khoá. Không có dòng nghĩa là không bị khoá
CREATE TABLE customers (
    name    TEXT    PRIMARY KEY,
    blocked BOOLEAN NOT NULL DEFAULT FALSE
);

-- Số lượng tối đa của một SKU trong một đơn. 0 = không giới hạn
ALTER TABLE products ADD COLUMN max_per_order INT NOT NULL DEFAULT 0;
