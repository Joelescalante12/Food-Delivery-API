package com.fooddelivery.food_delivery_api.controller;

import com.fooddelivery.food_delivery_api.domain.delivery.DeliveryService;
import com.fooddelivery.food_delivery_api.domain.delivery.DriverRequestResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DriverControllerTest {

    @Mock
    private DeliveryService deliveryService;

    @InjectMocks
    private DriverController driverController;

    @Test
    void exposesPendingRequestsEndpointAndReturnsServiceResults() throws NoSuchMethodException {
        var response = new DriverRequestResponse(4L, 22L, 11L, "Pickup", "Drop-off", "PENDING");
        when(deliveryService.viewRequest(8L)).thenReturn(List.of(response));

        assertEquals(List.of(response), driverController.viewRequests(8L));
        assertArrayEquals(
                new String[]{"/api/drivers/{driverId}/requests"},
                DriverController.class.getMethod("viewRequests", Long.class).getAnnotation(GetMapping.class).value()
        );
        verify(deliveryService).viewRequest(8L);
    }

    @Test
    void exposesDriverScopedAcceptAndRejectEndpoints() throws NoSuchMethodException {
        driverController.acceptRequest(8L, 22L);
        driverController.rejectRequest(8L, 22L);

        assertArrayEquals(
                new String[]{"/api/drivers/{driverId}/requests/{deliveryId}/accept"},
                DriverController.class.getMethod("acceptRequest", Long.class, Long.class)
                        .getAnnotation(PostMapping.class).value()
        );
        assertArrayEquals(
                new String[]{"/api/drivers/{driverId}/requests/{deliveryId}/reject"},
                DriverController.class.getMethod("rejectRequest", Long.class, Long.class)
                        .getAnnotation(PostMapping.class).value()
        );
        verify(deliveryService).acceptRequest(8L, 22L);
        verify(deliveryService).rejectRequest(8L, 22L);
    }
}
