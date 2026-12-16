package com.fooddelivery.food_delivery_api.domain.delivery;

import com.fooddelivery.food_delivery_api.domain.OrderStatus;
import com.fooddelivery.food_delivery_api.domain.driver.Driver;
import com.fooddelivery.food_delivery_api.domain.order.Order;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "delivery")
@Setter
@Getter
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(of = "id")
public class Delivery {
    //TODO: Something i forgot to take into account is the driver's payment
    //Si order tiene el address de la orden entonces deberia realmente darle el Point ?
    //Pregunta, para cada tabla necesito una entidad en java backend ? parece que si para usar el repository
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Id
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_id")
    private Order order;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "driver_id")//TODO: I have to add the driver id to the migration flyway
    private Driver driver;

    @Enumerated(EnumType.STRING)
    OrderStatus status;

    public Delivery(Order order, OrderStatus orderStatus) {
        this.order = order;
        this.status = orderStatus;

    }

    //Tengo que ver si realmente necesito mas data o soolo es esto : X
    //Con la order se puede obtener el id de address y el restaurante : X
    //Esto quiere decir que solo necesito esta entidad y algunos dto para enseñar al driver: X
    //pero no se si esta entidad necesita mas informacion o con esto es suficiente: X
    //Entonces se usara la clase order para obtener los demas datos yenviarlos al dto para que el driver lo vea cuando haga request
    //Tambien tengo qe evitar que se guarde el driver luego que llame al evento tengo qe buscar una forma en la que se vuelva a asignar a otro driver
    //e identificar al driver que cancelo para que no vuelva a llamarlo

}
