package com.fooddelivery.food_delivery_api.domain.restaurant;

import com.fooddelivery.food_delivery_api.domain.OrderStatus;
import com.fooddelivery.food_delivery_api.domain.user.User;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;


@Table(name = "restaurant")
@Entity(name = "Restaurant")
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@EqualsAndHashCode(of = "id")
public class Restaurant {
    //TODO: Operation hours
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String name;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "manager_user_id")
    private User managerUser;

    // Points to the row in the addresses table (the Mapbox id lives there).
    private Long addressId;

    @Enumerated(EnumType.STRING)
    private RestaurantStatus status;

    @Enumerated(EnumType.STRING)
    private FulfillmentType fulfillmentType;

    private LocalDateTime createdAt;


    public Restaurant(CreateRestaurantRequest data) {
        this.name = data.name();
        this.status = data.status();
        this.fulfillmentType = data.fulfillmentType();
        this.createdAt = LocalDateTime.now();
    }
}
