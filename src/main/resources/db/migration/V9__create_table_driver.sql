CREATE TABLE drivers (
     id BIGINT NOT NULL AUTO_INCREMENT,
     licenseNumber VARCHAR(50) NOT NULL UNIQUE,
     vehicleType VARCHAR(50) NOT NULL,
     status VARCHAR(50) NOT NULL,
     createdAt DATETIME NOT NULL,
     location POINT SRID 4326 NOT NULL,
     PRIMARY KEY (id),
     SPATIAL INDEX idx_driver_location (location)
) ENGINE=InnoDB;