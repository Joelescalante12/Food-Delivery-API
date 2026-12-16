package com.fooddelivery.food_delivery_api.domain.delivery;

import com.fooddelivery.food_delivery_api.domain.OrderStatus;
import com.fooddelivery.food_delivery_api.domain.address.Address;
import com.fooddelivery.food_delivery_api.domain.address.AddressEntityType;
import com.fooddelivery.food_delivery_api.domain.address.AddressRepository;
import com.fooddelivery.food_delivery_api.domain.address.MapboxAddressValidatorService;
import com.fooddelivery.food_delivery_api.domain.address.MapboxCoordinates;
import com.fooddelivery.food_delivery_api.domain.customer.Customer;
import com.fooddelivery.food_delivery_api.domain.driver.Driver;
import com.fooddelivery.food_delivery_api.domain.driver.LocateDriverNearbyEvent;
import com.fooddelivery.food_delivery_api.domain.order.Order;
import com.fooddelivery.food_delivery_api.domain.restaurant.Restaurant;
import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.ValidationException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.context.ApplicationEventPublisher;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DeliveryServiceTest {

    @Mock
    private DeliveryRepository deliveryRepository;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    @Mock
    private AddressRepository addressRepository;

    @Mock
    private MapboxAddressValidatorService mapboxAddressValidatorService;

    @Mock
    private DeliveryOfferRepository deliveryOfferRepository;

    @InjectMocks
    private DeliveryService deliveryService;

    @Test
    void listsOnlyPendingDriverOffersWithResolvedAddresses() {
        var offer = deliveryOffer();
        when(deliveryOfferRepository.findByDriver_IdAndStatus(8L, OrderStatus.PENDING))
                .thenReturn(List.of(offer));
        when(addressRepository.findById(30L)).thenReturn(Optional.of(
                new Address(30L, AddressEntityType.RESTAURANT, 3L, "restaurant-mapbox-id", "Restaurant", true)
        ));
        when(addressRepository.findById(50L)).thenReturn(Optional.of(
                new Address(50L, AddressEntityType.CUSTOMER, 5L, "customer-mapbox-id", "Customer", true)
        ));
        when(mapboxAddressValidatorService.resolveAddressTextFromMapboxId("restaurant-mapbox-id"))
                .thenReturn("123 Restaurant St, Food City");
        when(mapboxAddressValidatorService.resolveAddressTextFromMapboxId("customer-mapbox-id"))
                .thenReturn("456 Customer Ave, Food City");

        var requests = deliveryService.viewRequest(8L);

        assertEquals(1, requests.size());
        assertEquals(new DriverRequestResponse(
                40L,
                22L,
                11L,
                "123 Restaurant St, Food City",
                "456 Customer Ave, Food City",
                OrderStatus.PENDING.name()
        ), requests.get(0));
        verify(deliveryOfferRepository).findByDriver_IdAndStatus(8L, OrderStatus.PENDING);
    }

    @Test
    void returnsEmptyListWhenDriverHasNoPendingOffers() {
        when(deliveryOfferRepository.findByDriver_IdAndStatus(8L, OrderStatus.PENDING))
                .thenReturn(List.of());

        assertTrue(deliveryService.viewRequest(8L).isEmpty());

        verifyNoInteractions(addressRepository, mapboxAddressValidatorService);
    }

    @Test
    void acceptsOnlyThePendingRequestOwnedByTheDriver() {
        var offer = deliveryOffer();
        when(deliveryOfferRepository.findByDelivery_IdAndDriver_IdAndStatus(
                22L, 8L, OrderStatus.PENDING
        )).thenReturn(Optional.of(offer));

        deliveryService.acceptRequest(8L, 22L);

        assertEquals(OrderStatus.ACCEPTED, offer.getStatus());
        assertEquals(OrderStatus.ACCEPTED, offer.getDelivery().getStatus());
        assertEquals(8L, offer.getDelivery().getDriver().getId());
        assertEquals(8L, offer.getDelivery().getOrder().getDriver().getId());
    }

    @Test
    void rejectsRequestAndPublishesReassignmentEventWithoutRejectingDelivery() {
        var offer = deliveryOffer();
        when(deliveryOfferRepository.findByDelivery_IdAndDriver_IdAndStatus(
                22L, 8L, OrderStatus.PENDING
        )).thenReturn(Optional.of(offer));

        deliveryService.rejectRequest(8L, 22L);

        assertEquals(OrderStatus.REJECTED, offer.getStatus());
        assertEquals(OrderStatus.SEARCHING, offer.getDelivery().getStatus());
        verify(eventPublisher).publishEvent(new LocateDriverNearbyEvent(11L, 3L));
    }

    @Test
    void doesNotAllowAnotherDriverToAcceptTheRequest() {
        when(deliveryOfferRepository.findByDelivery_IdAndDriver_IdAndStatus(
                22L, 9L, OrderStatus.PENDING
        )).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class, () -> deliveryService.acceptRequest(9L, 22L));

        verifyNoInteractions(eventPublisher);
    }

    @Test
    void finalizesDeliveryWhenDriverIsWithinOneHundredMeters() {
        var delivery = deliveryWithCustomerAddress();
        var address = customerAddress();
        when(deliveryRepository.findById(1L)).thenReturn(Optional.of(delivery));
        when(addressRepository.findById(10L)).thenReturn(Optional.of(address));
        when(mapboxAddressValidatorService.resolveCoordinatesFromMapboxId("customer-mapbox-id"))
                .thenReturn(new MapboxCoordinates(0, 0));

        deliveryService.finalizeDelivery(1L, 0.0005, 0);

        assertEquals(OrderStatus.DELIVERED, delivery.getStatus());
        verify(deliveryRepository).save(delivery);
    }

    @Test
    void rejectsDeliveryWhenDriverIsMoreThanOneHundredMetersAway() {
        var delivery = deliveryWithCustomerAddress();
        when(deliveryRepository.findById(1L)).thenReturn(Optional.of(delivery));
        when(addressRepository.findById(10L)).thenReturn(Optional.of(customerAddress()));
        when(mapboxAddressValidatorService.resolveCoordinatesFromMapboxId("customer-mapbox-id"))
                .thenReturn(new MapboxCoordinates(0, 0));

        assertThrows(ValidationException.class,
                () -> deliveryService.finalizeDelivery(1L, 0.002, 0));

        assertEquals(OrderStatus.ACCEPTED, delivery.getStatus());
        verify(deliveryRepository, never()).save(delivery);
    }

    @Test
    void throwsNotFoundWhenDeliveryDoesNotExist() {
        when(deliveryRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class,
                () -> deliveryService.finalizeDelivery(99L, 0, 0));

        verifyNoInteractions(addressRepository, mapboxAddressValidatorService);
    }

    @Test
    void throwsNotFoundWhenCustomerAddressDoesNotExist() {
        var delivery = deliveryWithCustomerAddress();
        when(deliveryRepository.findById(1L)).thenReturn(Optional.of(delivery));
        when(addressRepository.findById(10L)).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class,
                () -> deliveryService.finalizeDelivery(1L, 0, 0));

        verifyNoInteractions(mapboxAddressValidatorService);
    }

    private Delivery deliveryWithCustomerAddress() {
        var customer = new Customer();
        customer.setId(5L);

        var order = new Order();
        order.setCustomer(customer);
        order.setAddressId(10L);

        var delivery = new Delivery();
        delivery.setOrder(order);
        delivery.setStatus(OrderStatus.ACCEPTED);
        return delivery;
    }

    private DeliveryOffer deliveryOffer() {
        var restaurant = new Restaurant();
        restaurant.setId(3L);
        restaurant.setAddressId(30L);

        var customer = new Customer();
        customer.setId(5L);

        var driver = new Driver();
        driver.setId(8L);

        var order = new Order();
        order.setId(11L);
        order.setCustomer(customer);
        order.setRestaurant(restaurant);
        order.setAddressId(50L);

        var delivery = new Delivery();
        delivery.setId(22L);
        delivery.setOrder(order);
        delivery.setStatus(OrderStatus.SEARCHING);

        return new DeliveryOffer(40L, delivery, driver, OrderStatus.PENDING);
    }

    private Address customerAddress() {
        return new Address(10L, AddressEntityType.CUSTOMER, 5L, "customer-mapbox-id", "Customer", true);
    }
}
