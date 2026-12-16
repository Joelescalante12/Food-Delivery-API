package com.fooddelivery.food_delivery_api.domain.restaurant;

import com.fooddelivery.food_delivery_api.domain.address.AddressEntityType;
import com.fooddelivery.food_delivery_api.domain.address.AddressService;
import com.fooddelivery.food_delivery_api.domain.order.OrderRepository;
import com.fooddelivery.food_delivery_api.domain.order.OrderResponse;
import com.fooddelivery.food_delivery_api.domain.user.UserRepository;
import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
@Service
@RequiredArgsConstructor
public class RestaurantService {
    private final RestaurantRepository restaurantRepository;
    private final OrderRepository orderRepository;
    private final AddressService addressService;
    private final UserRepository userRepository;

    @Transactional
    public RestaurantResponse createRestaurant(@Valid CreateRestaurantRequest data) {
        var manager = userRepository.findById(data.managerUserId()).orElseThrow(() ->
                new EntityNotFoundException("Manager user not found: " + data.managerUserId()));
        String mapboxId = addressService.resolveMapboxId(data.address());

        Restaurant restaurant = new Restaurant(data);
        restaurant.setManagerUser(manager);
        Restaurant saved = restaurantRepository.save(restaurant);

        var address = addressService.create(
                AddressEntityType.RESTAURANT,
                saved.getId(),
                mapboxId,
                data.address().label()
        );
        saved.setAddressId(address.getId());

        return new RestaurantResponse(restaurantRepository.save(saved));
    }

    public Page<RestaurantResponse> getAllRestaurants(Pageable paginacion){
        return restaurantRepository.findAll(paginacion)
                .map(RestaurantResponse::new);
    }

    public RestaurantResponse getRestaurant(Long id) {
        var restaurant = restaurantRepository.findById(id).orElseThrow(() -> new EntityNotFoundException("Restaurant not found with id: " + id));
        return new RestaurantResponse(restaurant);
    }

    public Page<OrderResponse> getAllRestaurantOrder(Long restaurantId, Pageable pagination) {
        return orderRepository.findAllByRestaurant_Id(restaurantId,pagination).map(OrderResponse::new);

    }
}
