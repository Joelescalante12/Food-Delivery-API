package com.fooddelivery.food_delivery_api.domain.customer;

import com.fooddelivery.food_delivery_api.domain.address.AddressEntityType;
import com.fooddelivery.food_delivery_api.domain.address.AddressService;
import com.fooddelivery.food_delivery_api.domain.order.OrderRepository;
import com.fooddelivery.food_delivery_api.domain.order.OrderResponse;
import com.fooddelivery.food_delivery_api.domain.user.User;
import com.fooddelivery.food_delivery_api.domain.user.UserRepository;
import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.ValidationException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CustomerService {

    private final CustomerRepository customerRepository;
    private final OrderRepository orderRepository;
    private final AddressService addressService;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional
    public CustomerResponse createCustomer(CreateCustomerRequest data) {
        if (userRepository.existsByEmail(data.email())) {
            throw new ValidationException("An account with this email already exists.");
        }
        String mapboxId = addressService.resolveMapboxId(data.address());

        User user = userRepository.save(new User(
                data.email(),
                data.phone(),
                passwordEncoder.encode(data.password())
        ));
        var customer = new Customer(data);
        customer.setUser(user);
        customer = customerRepository.save(customer);

        var address = addressService.create(
                AddressEntityType.CUSTOMER,
                customer.getId(),
                mapboxId,
                data.address().label()
        );
        customer.setAddressId(address.getId());

        return new CustomerResponse(customerRepository.save(customer));
    }


    @Transactional(readOnly = true)
    public CustomerResponse getCustomer(Long id) {

        var customer = customerRepository.findById(id).orElseThrow(() -> new EntityNotFoundException("Customer not found with id: " + id));

        return new CustomerResponse(customer);
    }

    public Page<OrderResponse> getAllCustomerOrders(Long customerId, Pageable pagination) {
        return orderRepository.findAllByCustomer_Id(customerId, pagination).map(OrderResponse::new);
    }
}
