package com.fooddelivery.food_delivery_api.domain.address;

import org.springframework.data.jpa.repository.JpaRepository;

public interface AddressRepository extends JpaRepository<Address, Long> {
    Address findByEntityTypeAndEntityId(String entityType, Long entityId);
}
