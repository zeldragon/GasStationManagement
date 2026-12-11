package com.example.gasstationmanagement.controller;

import com.example.gasstationmanagement.dto.request.ReplenishmentSettingsRequest;
import com.example.gasstationmanagement.dto.response.FuelDeliveryResponse;
import com.example.gasstationmanagement.dto.response.FuelTankResponse;
import com.example.gasstationmanagement.service.FuelDeliveryService;
import com.example.gasstationmanagement.service.FuelTankService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/tanks")
public class TankReplenishmentController {
    private final FuelTankService fuelTankService;
    private final FuelDeliveryService fuelDeliveryService;

    public TankReplenishmentController(FuelTankService fuelTankService, FuelDeliveryService fuelDeliveryService) {
        this.fuelTankService = fuelTankService;
        this.fuelDeliveryService = fuelDeliveryService;
    }

    @GetMapping("/{id}/deliveries")
    public List<FuelDeliveryResponse> getTankDeliveries(@PathVariable UUID id) {
        return fuelDeliveryService.getTankDeliveries(id);
    }

    @PatchMapping("/{id}/replenishment-settings")
    public FuelTankResponse updateReplenishmentSettings(
            @PathVariable UUID id,
            @Valid @RequestBody ReplenishmentSettingsRequest request
    ) {
        return fuelTankService.updateReplenishmentSettings(id, request);
    }

    @GetMapping("/low-fuel")
    public List<FuelTankResponse> getLowFuelTanks() {
        return fuelTankService.getTanksBelowReplenishmentThreshold();
    }
}
