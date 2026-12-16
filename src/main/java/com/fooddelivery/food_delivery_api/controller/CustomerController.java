package com.fooddelivery.food_delivery_api.controller;

import com.fooddelivery.food_delivery_api.domain.customer.CreateCustomerRequest;
import com.fooddelivery.food_delivery_api.domain.customer.CustomerResponse;
import com.fooddelivery.food_delivery_api.domain.customer.CustomerService;
import com.fooddelivery.food_delivery_api.domain.order.OrderResponse;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("customer")
public class CustomerController {
    @Autowired
    CustomerService customerService;

    @PostMapping("create")
    public ResponseEntity<CustomerResponse> createCustomer(@Valid @RequestBody CreateCustomerRequest data){
        var customer = customerService.createCustomer(data);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(customer);
    }

    @GetMapping("{id}")
    public CustomerResponse getCustomer(@PathVariable Long id){
        return customerService.getCustomer(id);
    }

    @GetMapping("{customerId}/orders")
    public ResponseEntity<Page<OrderResponse>> getAllCustomerOrders(@PathVariable Long customerId, @PageableDefault(size = 10, sort = "restaurant_id") Pageable pagination){
        Page<OrderResponse> customerOrders = customerService.getAllCustomerOrders(customerId, pagination);

        return ResponseEntity.ok(customerOrders);
    }
}
