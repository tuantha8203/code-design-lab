-- khách bị khoá không được checkout
ALTER TABLE customers ADD COLUMN blocked BOOLEAN NOT NULL DEFAULT FALSE;

-- số lượng tối đa của một SKU trong một đơn; 0 = không giới hạn
ALTER TABLE products ADD COLUMN max_per_order INT NOT NULL DEFAULT 0;