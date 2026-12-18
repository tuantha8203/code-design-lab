-- Từ V6, mã đã dùng nằm ở order_coupons, không còn ai đọc hay ghi cột này.
-- Còn đơn nào có mã chưa được chép sang thì dừng lại, để không mất dữ liệu.
DO $$
BEGIN
    IF EXISTS (SELECT 1
               FROM orders
               WHERE coupon_code IS NOT NULL
                 AND NOT EXISTS (SELECT 1
                                 FROM order_coupons
                                 WHERE order_coupons.order_id = orders.id
                                   AND order_coupons.coupon_code = orders.coupon_code)) THEN
        RAISE EXCEPTION 'orders.coupon_code còn mã chưa có trong order_coupons, không xóa cột';
    END IF;
END $$;

ALTER TABLE orders DROP COLUMN coupon_code;
