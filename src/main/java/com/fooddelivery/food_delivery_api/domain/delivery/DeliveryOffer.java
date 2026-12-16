package com.fooddelivery.food_delivery_api.domain.delivery;

import com.fooddelivery.food_delivery_api.domain.OrderStatus;
import com.fooddelivery.food_delivery_api.domain.driver.Driver;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "deliveryoffer")
@Setter
@Getter
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(of = "id")
public class DeliveryOffer {


    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "delivery_id")
    private Delivery delivery;

    @ManyToOne
    @JoinColumn(name = "driver_id")
    private Driver driver;

    //FOR THE MOMENT ILL USE ORDERSTATUS AND THEN I WILL SWITCH TO SOMETHING ACCORDING,
    private OrderStatus status;


    public DeliveryOffer(Delivery delivery, Driver driver, OrderStatus status) {
        this.delivery = delivery;
        this.driver = driver;
        this.status = status;
    }
}
