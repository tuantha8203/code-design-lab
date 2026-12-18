-- Cách giao đã chọn cho giỏ. Không có dòng nghĩa là STANDARD
CREATE TABLE cart_shipping_methods (
    customer        TEXT PRIMARY KEY,
    shipping_method TEXT NOT NULL
);

-- Cách giao của đơn. Đơn cũ đều là giao thường
ALTER TABLE orders ADD COLUMN shipping_method TEXT NOT NULL DEFAULT 'STANDARD';
