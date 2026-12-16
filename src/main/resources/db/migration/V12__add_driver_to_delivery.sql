ALTER TABLE delivery
    ADD COLUMN driver_id BIGINT NULL,
    ADD CONSTRAINT fk_delivery_driver
        FOREIGN KEY (driver_id)
        REFERENCES drivers(id);
