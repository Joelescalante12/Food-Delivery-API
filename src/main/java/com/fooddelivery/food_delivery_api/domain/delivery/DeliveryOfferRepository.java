package com.fooddelivery.food_delivery_api.domain.delivery;

import com.fooddelivery.food_delivery_api.domain.OrderStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DeliveryOfferRepository extends JpaRepository<DeliveryOffer, Long> {
    List<DeliveryOffer> findByDriver_Id(Long driverId);

    List<DeliveryOffer> findByDriver_IdAndStatus(Long driverId, OrderStatus status);

    Optional<DeliveryOffer> findByDelivery_IdAndDriver_IdAndStatus(
            Long deliveryId,
            Long driverId,
            OrderStatus status
    );
}
