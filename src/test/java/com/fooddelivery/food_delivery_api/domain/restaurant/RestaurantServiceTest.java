package com.fooddelivery.food_delivery_api.domain.restaurant;

import com.fooddelivery.food_delivery_api.domain.address.Address;
import com.fooddelivery.food_delivery_api.domain.address.AddressEntityType;
import com.fooddelivery.food_delivery_api.domain.address.AddressService;
import com.fooddelivery.food_delivery_api.domain.address.RecordAddress;
import com.fooddelivery.food_delivery_api.domain.order.OrderRepository;
import com.fooddelivery.food_delivery_api.domain.user.User;
import com.fooddelivery.food_delivery_api.domain.user.UserRepository;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RestaurantServiceTest {

    @Mock
    private RestaurantRepository restaurantRepository;

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private AddressService addressService;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private RestaurantService restaurantService;

    @Test
    void linksNewRestaurantToExistingManager() {
        var addressData = new RecordAddress("10 Main St", "Springfield", "IL", 62701, "US", "Restaurant");
        var request = new CreateRestaurantRequest(
                "Good Food", addressData, RestaurantStatus.OPEN, FulfillmentType.DELIVERY, 12L
        );
        var manager = new User("manager@example.com", "555-0100", "$2a$hash");
        manager.setId(12L);
        when(userRepository.findById(12L)).thenReturn(java.util.Optional.of(manager));
        when(addressService.resolveMapboxId(addressData)).thenReturn("mapbox-address-id");
        doAnswer(invocation -> {
            Restaurant restaurant = invocation.getArgument(0);
            restaurant.setId(30L);
            return restaurant;
        }).when(restaurantRepository).save(any(Restaurant.class));
        when(addressService.create(
                AddressEntityType.RESTAURANT, 30L, "mapbox-address-id", "Restaurant"
        )).thenReturn(new Address(
                40L, AddressEntityType.RESTAURANT, 30L, "mapbox-address-id", "Restaurant", true
        ));

        var response = restaurantService.createRestaurant(request);

        assertEquals(12L, response.managerUserId());
        assertEquals("Good Food", response.name());
        verify(restaurantRepository, org.mockito.Mockito.times(2)).save(any(Restaurant.class));
    }

    @Test
    void rejectsUnknownManagerBeforeCreatingRestaurant() {
        var request = new CreateRestaurantRequest(
                "Good Food",
                new RecordAddress("10 Main St", "Springfield", "IL", 62701, "US", "Restaurant"),
                RestaurantStatus.OPEN,
                FulfillmentType.DELIVERY,
                99L
        );
        when(userRepository.findById(99L)).thenReturn(java.util.Optional.empty());

        assertThrows(EntityNotFoundException.class, () -> restaurantService.createRestaurant(request));

        verify(restaurantRepository, never()).save(any(Restaurant.class));
    }
}
