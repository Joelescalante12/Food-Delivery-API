package com.fooddelivery.food_delivery_api.domain.delivery;

import com.fooddelivery.food_delivery_api.domain.OrderStatus;
import com.fooddelivery.food_delivery_api.domain.address.Address;
import com.fooddelivery.food_delivery_api.domain.address.AddressEntityType;
import com.fooddelivery.food_delivery_api.domain.address.AddressRepository;
import com.fooddelivery.food_delivery_api.domain.address.MapboxAddressValidatorService;
import com.fooddelivery.food_delivery_api.domain.driver.LocateDriverNearbyEvent;
import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.ValidationException;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class DeliveryService {

    private static final double MAX_FINALIZATION_DISTANCE_METERS = 100.0;
    private static final double EARTH_RADIUS_METERS = 6_371_000.0;
    private final DeliveryRepository deliveryRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final AddressRepository addressRepository;
    private final MapboxAddressValidatorService mapboxAddressValidatorService;
    private final DeliveryOfferRepository deliveryOfferRepository;


    @Transactional(readOnly = true)
    public List<DriverRequestResponse> viewRequest(Long driverId) {
        return deliveryOfferRepository.findByDriver_IdAndStatus(driverId, OrderStatus.PENDING)
                .stream()
                .map(this::toDriverRequestResponse)
                .toList();
    }

    @Transactional
    public void acceptRequest(Long driverId, Long deliveryId) {
        var offer = findPendingOffer(driverId, deliveryId);
        var delivery = requireAvailableDelivery(offer);
        var order = delivery.getOrder();
        if (order == null || offer.getDriver() == null) {
            throw new EntityNotFoundException("Request is missing its order or driver.");
        }

        order.updateOrderColoumnDriverId(offer.getDriver());
        delivery.setDriver(offer.getDriver());
        delivery.setStatus(OrderStatus.ACCEPTED);
        offer.setStatus(OrderStatus.ACCEPTED);
    }

    @Transactional
    public void rejectRequest(Long driverId, Long deliveryId) {
        var offer = findPendingOffer(driverId, deliveryId);
        var delivery = requireAvailableDelivery(offer);
        var order = delivery.getOrder();
        if (order == null || order.getId() == null || order.getRestaurant() == null
                || order.getRestaurant().getId() == null) {
            throw new EntityNotFoundException("Request is missing its order or restaurant.");
        }

        offer.setStatus(OrderStatus.REJECTED);
        eventPublisher.publishEvent(
                new LocateDriverNearbyEvent(order.getId(), order.getRestaurant().getId())
        );
    }

    @Transactional
    public void finalizeDelivery(Long deliveryId, double longitude, double latitude) {
        validateCoordinates(longitude, latitude, "Driver");

        var delivery = deliveryRepository.findById(deliveryId).orElseThrow(() ->
                new EntityNotFoundException("Delivery not found: " + deliveryId));

        var order = delivery.getOrder();
        if (order == null || order.getAddressId() == null) {
            throw new ValidationException("Delivery has no customer address.");
        }

        var address = addressRepository.findById(order.getAddressId()).orElseThrow(() ->
                new EntityNotFoundException("Customer delivery address not found."));

        if (address.getEntityType() != AddressEntityType.CUSTOMER
                || order.getCustomer() == null
                || order.getCustomer().getId() == null
                || !order.getCustomer().getId().equals(address.getEntityId())) {
            throw new ValidationException("Order delivery address is not associated with its customer.");
        }

        if (address.getMapboxId() == null || address.getMapboxId().isBlank()) {
            throw new ValidationException("Customer delivery address has no Mapbox ID.");
        }

        var customerCoordinates =
                mapboxAddressValidatorService.resolveCoordinatesFromMapboxId(address.getMapboxId());
        validateCoordinates(
                customerCoordinates.longitude(),
                customerCoordinates.latitude(),
                "Customer"
        );
        double distanceMeters = distanceInMeters(
                longitude,
                latitude,
                customerCoordinates.longitude(),
                customerCoordinates.latitude()
        );

        if (distanceMeters > MAX_FINALIZATION_DISTANCE_METERS) {
            throw new ValidationException("Driver must be within 100 meters of the customer to finalize the delivery.");
        }

        delivery.setStatus(OrderStatus.DELIVERED);
        deliveryRepository.save(delivery);
    }

    private void validateCoordinates(double longitude, double latitude, String locationName) {
        if (!Double.isFinite(longitude) || longitude < -180 || longitude > 180
                || !Double.isFinite(latitude) || latitude < -90 || latitude > 90) {
            throw new ValidationException(locationName + " coordinates are invalid.");
        }
    }

    private double distanceInMeters(double longitude1, double latitude1, double longitude2, double latitude2) {
        double latitudeDifference = Math.toRadians(latitude2 - latitude1);
        double longitudeDifference = Math.toRadians(longitude2 - longitude1);
        double firstLatitude = Math.toRadians(latitude1);
        double secondLatitude = Math.toRadians(latitude2);

        double haversine = Math.pow(Math.sin(latitudeDifference / 2), 2)
                + Math.cos(firstLatitude) * Math.cos(secondLatitude)
                * Math.pow(Math.sin(longitudeDifference / 2), 2);
        haversine = Math.min(1.0, haversine);

        return 2 * EARTH_RADIUS_METERS
                * Math.atan2(Math.sqrt(haversine), Math.sqrt(1 - haversine));
    }

    private DriverRequestResponse toDriverRequestResponse(DeliveryOffer offer) {
        var delivery = offer.getDelivery();
        var order = delivery == null ? null : delivery.getOrder();
        if (delivery == null || delivery.getId() == null || order == null || order.getId() == null) {
            throw new EntityNotFoundException("Delivery request is missing its delivery or order.");
        }

        var restaurant = order.getRestaurant();
        if (restaurant == null || restaurant.getId() == null || restaurant.getAddressId() == null) {
            throw new ValidationException("Delivery request has no restaurant pickup address.");
        }
        var customer = order.getCustomer();
        if (customer == null || customer.getId() == null || order.getAddressId() == null) {
            throw new ValidationException("Delivery request has no customer delivery address.");
        }

        var pickupAddress = requireAddress(
                restaurant.getAddressId(),
                AddressEntityType.RESTAURANT,
                restaurant.getId(),
                "Restaurant pickup"
        );
        var deliveryAddress = requireAddress(
                order.getAddressId(),
                AddressEntityType.CUSTOMER,
                customer.getId(),
                "Customer delivery"
        );

        return new DriverRequestResponse(
                offer.getId(),
                delivery.getId(),
                order.getId(),
                mapboxAddressValidatorService.resolveAddressTextFromMapboxId(pickupAddress.getMapboxId()),
                mapboxAddressValidatorService.resolveAddressTextFromMapboxId(deliveryAddress.getMapboxId()),
                offer.getStatus().name()
        );
    }

    private Address requireAddress(Long addressId, AddressEntityType entityType, Long entityId, String label) {
        var address = addressRepository.findById(addressId).orElseThrow(() ->
                new EntityNotFoundException(label + " address not found."));
        if (address.getEntityType() != entityType || !entityId.equals(address.getEntityId())) {
            throw new ValidationException(label + " address is not associated with its owner.");
        }
        if (address.getMapboxId() == null || address.getMapboxId().isBlank()) {
            throw new ValidationException(label + " address has no Mapbox ID.");
        }
        return address;
    }

    private DeliveryOffer findPendingOffer(Long driverId, Long deliveryId) {
        return deliveryOfferRepository.findByDelivery_IdAndDriver_IdAndStatus(
                        deliveryId,
                        driverId,
                        OrderStatus.PENDING
                )
                .orElseThrow(() -> new EntityNotFoundException(
                        "Pending request not found for driver " + driverId + " and delivery " + deliveryId + "."
                ));
    }

    private Delivery requireAvailableDelivery(DeliveryOffer offer) {
        var delivery = offer.getDelivery();
        if (delivery == null || delivery.getStatus() != OrderStatus.SEARCHING) {
            throw new ValidationException("Delivery request is no longer available.");
        }
        return delivery;
    }

}
