CREATE TABLE users (
    user_id BIGINT NOT NULL AUTO_INCREMENT,
    email VARCHAR(255) NOT NULL,
    phone_number VARCHAR(50) NOT NULL,
    password_hash VARCHAR(255) NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (user_id),
    CONSTRAINT uk_users_email UNIQUE (email)
);

INSERT INTO users (email, phone_number, password_hash, created_at)
SELECT email, phone, NULL, CURRENT_TIMESTAMP
FROM customer;

ALTER TABLE customer
    ADD COLUMN user_id BIGINT NULL;

UPDATE customer c
JOIN users u ON u.email = c.email
SET c.user_id = u.user_id;

ALTER TABLE customer
    MODIFY COLUMN user_id BIGINT NOT NULL,
    ADD CONSTRAINT uk_customer_user_id UNIQUE (user_id),
    ADD CONSTRAINT fk_customer_user
        FOREIGN KEY (user_id) REFERENCES users(user_id),
    DROP COLUMN email,
    DROP COLUMN phone;

ALTER TABLE drivers
    ADD COLUMN user_id BIGINT NULL,
    ADD CONSTRAINT uk_drivers_user_id UNIQUE (user_id),
    ADD CONSTRAINT fk_drivers_user
        FOREIGN KEY (user_id) REFERENCES users(user_id);

ALTER TABLE restaurant
    ADD COLUMN manager_user_id BIGINT NULL,
    ADD INDEX idx_restaurant_manager_user_id (manager_user_id),
    ADD CONSTRAINT fk_restaurant_manager_user
        FOREIGN KEY (manager_user_id) REFERENCES users(user_id);
