package com.fooddelivery.food_delivery_api.domain.driver;

import com.fooddelivery.food_delivery_api.domain.OrderStatus;
import com.fooddelivery.food_delivery_api.domain.address.Address;
import com.fooddelivery.food_delivery_api.domain.address.AddressRepository;
import com.fooddelivery.food_delivery_api.domain.address.MapboxAddressValidatorService;
import com.fooddelivery.food_delivery_api.domain.address.MapboxCoordinates;
import com.fooddelivery.food_delivery_api.domain.delivery.Delivery;
import com.fooddelivery.food_delivery_api.domain.delivery.DeliveryOfferRepository;
import com.fooddelivery.food_delivery_api.domain.delivery.DeliveryRepository;
import com.fooddelivery.food_delivery_api.domain.order.Order;
import com.fooddelivery.food_delivery_api.domain.order.OrderRepository;
import com.fooddelivery.food_delivery_api.domain.restaurant.Restaurant;
import com.fooddelivery.food_delivery_api.domain.restaurant.RestaurantRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DriverEventListenerTest {

    @Mock
    private DriverRepository driverRepository;

    @Mock
    private RestaurantRepository restaurantRepository;

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private AddressRepository addressRepository;

    @Mock
    private MapboxAddressValidatorService mapboxAddressValidatorService;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    @Mock
    private DeliveryRepository deliveryRepository;

    @Mock
    private DeliveryOfferRepository deliveryOfferRepository;

    @InjectMocks
    private DriverEventListener listener;

    @Test
    void createsOfferForNearestOnlineDriver() {
        var event = new LocateDriverNearbyEvent(1L, 2L);
        var order = new Order();
        order.setId(1L);
        var restaurant = new Restaurant();
        restaurant.setAddressId(3L);
        var address = new Address();
        address.setMapboxId("mapbox-id");
        var delivery = new Delivery();
        delivery.setId(4L);
        var driver = new Driver();
        driver.setStatus(DriverStatus.ONLINE);

        when(orderRepository.findById(1L)).thenReturn(Optional.of(order));
        when(restaurantRepository.findById(2L)).thenReturn(Optional.of(restaurant));
        when(addressRepository.findByEntityTypeAndEntityId("RESTAURANT", 3L)).thenReturn(address);
        when(deliveryRepository.findByOrderId(1L)).thenReturn(Optional.of(delivery));
        when(mapboxAddressValidatorService.resolveCoordinatesFromMapboxId("mapbox-id"))
                .thenReturn(new MapboxCoordinates(-73.985667, 40.74843));
        when(driverRepository.findNearestOnlineDriver(-73.985667, 40.74843, 5000.0, 4L))
                .thenReturn(Optional.of(driver));

        listener.handleAssignDriverToNewOrder(event);

        verify(deliveryOfferRepository).save(argThat(offer ->
                offer.getDelivery() == delivery
                        && offer.getDriver() == driver
                        && offer.getStatus() == OrderStatus.PENDING));
        verify(driverRepository, never()).save(any());
        verify(orderRepository, never()).save(any());
    }

    @Test
    void expandsSearchAndLeavesOrderUnassignedWhenNoDriverIsFound() {
        var event = new LocateDriverNearbyEvent(1L, 2L);
        var order = new Order();
        order.setId(1L);
        var restaurant = new Restaurant();
        restaurant.setAddressId(3L);
        var address = new Address();
        address.setMapboxId("mapbox-id");
        var delivery = new Delivery();
        delivery.setId(4L);

        when(orderRepository.findById(1L)).thenReturn(Optional.of(order));
        when(restaurantRepository.findById(2L)).thenReturn(Optional.of(restaurant));
        when(addressRepository.findByEntityTypeAndEntityId("RESTAURANT", 3L)).thenReturn(address);
        when(deliveryRepository.findByOrderId(1L)).thenReturn(Optional.of(delivery));
        when(mapboxAddressValidatorService.resolveCoordinatesFromMapboxId("mapbox-id"))
                .thenReturn(new MapboxCoordinates(-73.985667, 40.74843));
        when(driverRepository.findNearestOnlineDriver(anyDouble(), anyDouble(), anyDouble(), eq(4L)))
                .thenReturn(Optional.empty());

        listener.handleAssignDriverToNewOrder(event);

        verify(driverRepository).findNearestOnlineDriver(-73.985667, 40.74843, 5000.0, 4L);
        verify(driverRepository).findNearestOnlineDriver(-73.985667, 40.74843, 10000.0, 4L);
        verify(driverRepository).findNearestOnlineDriver(-73.985667, 40.74843, 15000.0, 4L);
        verify(driverRepository).findNearestOnlineDriver(-73.985667, 40.74843, 20000.0, 4L);
        verify(driverRepository).findNearestOnlineDriver(-73.985667, 40.74843, 25000.0, 4L);
        verifyNoMoreInteractions(driverRepository);
        verify(orderRepository, never()).save(order);
        verifyNoInteractions(deliveryOfferRepository);
    }
}
