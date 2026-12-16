package com.fooddelivery.food_delivery_api.domain.driver;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface DriverRepository extends JpaRepository<Driver, Long> {

    @Query(value = """
        SELECT d.*
        FROM drivers d
        WHERE d.status = 'ONLINE'
          AND NOT EXISTS (
              SELECT 1
              FROM delivery_offers o
              WHERE o.delivery_id = :deliveryId
                AND o.driver_id = d.id
          )
          AND ST_Distance_Sphere(
                d.location,
                ST_SRID(POINT(:longitude, :latitude), 4326)
              ) <= :radiusMeters
        ORDER BY ST_Distance_Sphere(
                d.location,
                ST_SRID(POINT(:longitude, :latitude), 4326)
              )
        LIMIT 1
        FOR UPDATE SKIP LOCKED
        """, nativeQuery = true)
    Optional<Driver> findNearestOnlineDriver(
            @Param("longitude") double longitude,
            @Param("latitude") double latitude,
            @Param("radiusMeters") double radiusMeters,
            @Param("deliveryId") Long deliveryId
    );

}
