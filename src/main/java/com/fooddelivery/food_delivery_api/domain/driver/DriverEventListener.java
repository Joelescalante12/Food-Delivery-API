package com.fooddelivery.food_delivery_api.domain.driver;

import com.fooddelivery.food_delivery_api.domain.OrderStatus;
import com.fooddelivery.food_delivery_api.domain.address.AddressRepository;
import com.fooddelivery.food_delivery_api.domain.address.MapboxAddressValidatorService;
import com.fooddelivery.food_delivery_api.domain.delivery.Delivery;
import com.fooddelivery.food_delivery_api.domain.delivery.DeliveryOffer;
import com.fooddelivery.food_delivery_api.domain.delivery.DeliveryOfferRepository;
import com.fooddelivery.food_delivery_api.domain.delivery.DeliveryRepository;
import com.fooddelivery.food_delivery_api.domain.order.OrderRepository;
import com.fooddelivery.food_delivery_api.domain.restaurant.RestaurantRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@RequiredArgsConstructor
@Slf4j
public class DriverEventListener {

    private static final double DEFAULT_SEARCH_RADIUS_METERS = 5000.0;
    private static final double SEARCH_RADIUS_INCREMENT_METERS = 5000.0;
    private static final double MAX_SEARCH_RADIUS_METERS = 25000.0;

    private final DriverRepository driverRepository;
    private final RestaurantRepository restaurantRepository;
    private final OrderRepository orderRepository;
    private final AddressRepository addressRepository;
    private final MapboxAddressValidatorService mapboxAddressValidatorService;
    private final ApplicationEventPublisher eventPublisher;
    private final DeliveryRepository deliveryRepository;
   private final DeliveryOfferRepository deliveryOfferRepository;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void handleAssignDriverToNewOrder(LocateDriverNearbyEvent event) {
        var order = orderRepository.findById(event.orderId()).orElseThrow(() ->
                new EntityNotFoundException("Order not found: " + event.orderId()));

        var restaurant = restaurantRepository.findById(event.restaurantId()).orElseThrow(() ->
                new EntityNotFoundException("Restaurant not found: " + event.restaurantId()));

        if (restaurant.getAddressId() == null) {
            log.warn("Cannot assign a driver to order {} because restaurant {} has no address.",
                    event.orderId(), event.restaurantId());
            return;
        }

        var address = addressRepository.findByEntityTypeAndEntityId("RESTAURANT", restaurant.getAddressId());
        if (address == null || address.getMapboxId() == null || address.getMapboxId().isBlank()) {
            log.warn("Cannot assign a driver to order {} because restaurant {} has no valid Mapbox address.",
                    event.orderId(), event.restaurantId());
            return;
        }

        // 1. Get existing delivery if retrying after rejection, or create it once
        var delivery = deliveryRepository.findByOrderId(order.getId())
                .orElseGet(() -> deliveryRepository.save(new Delivery(order, OrderStatus.SEARCHING)));

        var coordinates = mapboxAddressValidatorService.resolveCoordinatesFromMapboxId(address.getMapboxId());

        // 2. Exclude drivers already in delivery_offers for this deliveryId
        Driver nearestDriver = findNearestDriver(coordinates.longitude(), coordinates.latitude(), delivery.getId());

        if (nearestDriver == null) {
            log.warn("No ONLINE driver found for order {} within {} meters.",
                    event.orderId(), MAX_SEARCH_RADIUS_METERS);
            return;
        }

        // 3. Save only the new offer
        deliveryOfferRepository.save(new DeliveryOffer(delivery, nearestDriver, OrderStatus.PENDING));
    }




    private Driver findNearestDriver(double longitude, double latitude, Long deliveryId) {
        for (double radius = DEFAULT_SEARCH_RADIUS_METERS;
             radius <= MAX_SEARCH_RADIUS_METERS;
             radius += SEARCH_RADIUS_INCREMENT_METERS) {
            var nearestDriver = driverRepository.findNearestOnlineDriver(
                    longitude, latitude, radius, deliveryId
            );
            if (nearestDriver.isPresent()) {
                return nearestDriver.get();
            }
        }

        return null;
    }

}
