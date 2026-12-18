-- Điểm thưởng. Khách cũ bắt đầu từ 0, các đơn cũ không được cộng bù
ALTER TABLE customers ADD COLUMN points BIGINT NOT NULL DEFAULT 0;
