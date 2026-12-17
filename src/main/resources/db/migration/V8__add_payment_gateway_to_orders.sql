-- cổng đã thu tiền đơn; đơn cũ trước CR7 coi như trả bằng fakepay
ALTER TABLE orders ADD COLUMN payment_gateway TEXT NOT NULL DEFAULT 'fakepay';