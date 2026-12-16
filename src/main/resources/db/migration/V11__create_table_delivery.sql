CREATE TABLE delivery(
    id BIGINT NOT NULL AUTO_INCREMENT,
    order_id BIGINT NOT NULL,
    status VARCHAR(50) NOT NULL,

    PRIMARY KEY(id),

    CONSTRAINT fk_delivery_order
        FOREIGN KEY (order_id)
            REFERENCES orders(id)
)