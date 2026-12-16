package com.fooddelivery.food_delivery_api.domain.customer;



import com.fooddelivery.food_delivery_api.domain.order.Order;
import com.fooddelivery.food_delivery_api.domain.user.User;
import jakarta.persistence.*;
import lombok.*;

import java.util.List;

@Entity
@Table(name = "customer")
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@EqualsAndHashCode(of = "id")
public class Customer {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String firstName;

    private String lastName;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    // User can have an address because this way we can show him restaurants nearby.
    // Points to the row in the addresses table (the Mapbox id lives there).
    private Long addressId;

    private Boolean isActive;

    @OneToMany(mappedBy = "customer", cascade = CascadeType.ALL)
    private List<Order> orders;

    public Customer(CreateCustomerRequest data) {
        this.firstName = data.firstName();
        this.lastName = data.lastName();

        this.isActive = true; // Default active state for new customers
    }
}
