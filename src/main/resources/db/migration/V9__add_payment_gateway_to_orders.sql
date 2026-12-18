-- Cổng đã thu tiền đơn, để hoàn tiền qua đúng cổng đó. Đơn cũ coi như trả bằng fakepay
ALTER TABLE orders ADD COLUMN payment_gateway TEXT NOT NULL DEFAULT 'fakepay';
