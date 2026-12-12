CREATE TABLE products (
    sku   TEXT PRIMARY KEY,
    name  TEXT NOT NULL,
    price BIGINT NOT NULL,
    stock INT NOT NULL
);