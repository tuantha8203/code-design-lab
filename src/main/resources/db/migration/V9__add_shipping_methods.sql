-- phương thức giao đã chọn cho giỏ; mỗi khách tối đa 1 dòng, không có dòng = STANDARD
CREATE TABLE cart_shipping_methods (
    customer        TEXT PRIMARY KEY,
    shipping_method TEXT NOT NULL
);

-- phương thức giao của đơn; đơn cũ trước CR10 coi như STANDARD
ALTER TABLE orders ADD COLUMN shipping_method TEXT NOT NULL DEFAULT 'STANDARD';