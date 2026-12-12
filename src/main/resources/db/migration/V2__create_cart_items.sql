CREATE TABLE cart_items (
    customer TEXT NOT NULL,
    sku      TEXT NOT NULL REFERENCES products (sku),
    quantity INT  NOT NULL,
    PRIMARY KEY (customer, sku)
);