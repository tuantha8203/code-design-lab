CREATE TABLE order_coupons (
    order_id    BIGINT NOT NULL REFERENCES orders(id),
    coupon_code TEXT   NOT NULL REFERENCES coupons(code),
    discount    BIGINT NOT NULL,
    PRIMARY KEY (order_id, coupon_code)
);

INSERT INTO order_coupons (order_id, coupon_code, discount)
SELECT id, coupon_code, discount
FROM orders
WHERE coupon_code IS NOT NULL;