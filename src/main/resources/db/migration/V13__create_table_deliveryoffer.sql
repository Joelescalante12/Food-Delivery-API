CREATE TABLE deliveryoffer (
    id BIGINT NOT NULL AUTO_INCREMENT,
    delivery_id BIGINT NOT NULL,
    driver_id BIGINT NOT NULL,
    status INT NOT NULL,

    PRIMARY KEY (id),
    INDEX idx_deliveryoffer_delivery_id (delivery_id),
    INDEX idx_deliveryoffer_driver_id (driver_id),

    CONSTRAINT fk_deliveryoffer_delivery
        FOREIGN KEY (delivery_id)
        REFERENCES delivery(id),

    CONSTRAINT fk_deliveryoffer_driver
        FOREIGN KEY (driver_id)
        REFERENCES drivers(id)
);
