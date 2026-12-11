package com.example.gasstationmanagement.controller;

import com.example.gasstationmanagement.exception.BusinessException;
import com.example.gasstationmanagement.exception.GlobalExceptionHandler;
import com.example.gasstationmanagement.exception.NotFoundException;
import com.example.gasstationmanagement.service.FuelAnalyticsService;
import com.example.gasstationmanagement.service.FuelDeliveryService;
import com.example.gasstationmanagement.service.FuelTankService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class HttpErrorHandlingTest {
    private MockMvc mvc;
    private FuelTankService fuelTankService;
    private FuelDeliveryService fuelDeliveryService;

    @BeforeEach
    void setUp() {
        fuelTankService = mock(FuelTankService.class);
        fuelDeliveryService = mock(FuelDeliveryService.class);
        mvc = MockMvcBuilders.standaloneSetup(
                        new FuelAnalyticsController(mock(FuelAnalyticsService.class)),
                        new FuelTankController(fuelTankService),
                        new FuelDeliveryController(fuelDeliveryService)
                )
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void missingAnalyticsParameterReturns400() throws Exception {
        mvc.perform(get("/analytics/fuel-movements")
                        .param("to", "2026-11-25T00:00:00"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("MISSING_PARAMETER"));
    }

    @Test
    void malformedDateReturns400() throws Exception {
        mvc.perform(get("/analytics/fuel-movements")
                        .param("from", "not-a-date")
                        .param("to", "2026-11-25T00:00:00"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_PARAMETER"));
    }

    @Test
    void reversedAnalyticsPeriodReturns400() throws Exception {
        mvc.perform(get("/analytics/fuel-movements")
                        .param("from", "2026-11-26T00:00:00")
                        .param("to", "2026-11-25T00:00:00"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_PERIOD"));
    }

    @Test
    void malformedUuidReturns400() throws Exception {
        mvc.perform(get("/fuel-tanks/not-a-uuid/movements"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_PARAMETER"));
    }

    @Test
    void malformedJsonReturns400() throws Exception {
        mvc.perform(post("/fuel-tanks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{invalid"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST_BODY"));
    }

    @Test
    void unknownTankReturns404() throws Exception {
        UUID tankId = UUID.randomUUID();
        when(fuelTankService.getFuelMovementHistory(tankId))
                .thenThrow(new NotFoundException("Fuel tank not found with id: " + tankId));

        mvc.perform(get("/fuel-tanks/{id}/movements", tankId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
    }

    @Test
    void businessConflictReturns409() throws Exception {
        UUID deliveryId = UUID.randomUUID();
        when(fuelDeliveryService.completeFuelDelivery(any(UUID.class)))
                .thenThrow(new BusinessException("TANK_OVERFLOW", "Tank overflow"));

        mvc.perform(post("/fuel-deliveries/{id}/complete", deliveryId))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("TANK_OVERFLOW"));
    }
}
