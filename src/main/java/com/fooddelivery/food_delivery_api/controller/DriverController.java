package com.fooddelivery.food_delivery_api.controller;

import com.fooddelivery.food_delivery_api.domain.delivery.DeliveryService;
import com.fooddelivery.food_delivery_api.domain.delivery.FinalizeDeliveryRequest;
import com.fooddelivery.food_delivery_api.domain.delivery.DriverRequestResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequiredArgsConstructor
public class DriverController {

    private final DeliveryService deliveryService;

    @GetMapping("/api/drivers/{driverId}/requests")
    public List<DriverRequestResponse> viewRequests(@PathVariable Long driverId) {
        return deliveryService.viewRequest(driverId);
    }

    @PostMapping("/api/drivers/{driverId}/requests/{deliveryId}/accept")
    public void acceptRequest(
            @PathVariable Long driverId,
            @PathVariable Long deliveryId
    ) {
        deliveryService.acceptRequest(driverId, deliveryId);
    }

    @PostMapping("/api/drivers/{driverId}/requests/{deliveryId}/reject")
    public void rejectRequest(
            @PathVariable Long driverId,
            @PathVariable Long deliveryId
    ) {
        deliveryService.rejectRequest(driverId, deliveryId);
    }

    @PostMapping("/request/{id}/finalize")
    public void finalizeDelivery(
            @PathVariable Long id,
            @Valid @RequestBody FinalizeDeliveryRequest request
    ) {
        deliveryService.finalizeDelivery(id, request.longitude(), request.latitude());
    }
}
