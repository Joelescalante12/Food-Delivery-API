ALTER TABLE orders
    ADD COLUMN driver_id BIGINT NULL,
    ADD CONSTRAINT fk_order_driver
        FOREIGN KEY (driver_id)
        REFERENCES drivers(id);
