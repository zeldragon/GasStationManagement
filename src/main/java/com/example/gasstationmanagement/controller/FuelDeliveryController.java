package com.example.gasstationmanagement.controller;

import com.example.gasstationmanagement.dto.request.ChangeDeliveryStatusRequest;
import com.example.gasstationmanagement.dto.request.CreateFuelDeliveryRequest;
import com.example.gasstationmanagement.dto.response.FuelDeliveryResponse;
import com.example.gasstationmanagement.enums.FuelDeliveryStatus;
import com.example.gasstationmanagement.enums.SourceStatus;
import com.example.gasstationmanagement.service.FuelDeliveryService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping({"/deliveries", "/fuel-deliveries"})
public class FuelDeliveryController {
    private final FuelDeliveryService fuelDeliveryService;

    public FuelDeliveryController(FuelDeliveryService fuelDeliveryService) {
        this.fuelDeliveryService = fuelDeliveryService;
    }

    @PostMapping
    public ResponseEntity <FuelDeliveryResponse> createFuelDelivery(
            @Valid @RequestBody CreateFuelDeliveryRequest request
    ) {
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(fuelDeliveryService.createFuelDelivery(request));
    }

    @GetMapping
    public List<FuelDeliveryResponse> getDeliveries(
            @RequestParam(required = false) UUID tankId,
            @RequestParam(required = false) UUID fuelTypeId,
            @RequestParam(required = false) FuelDeliveryStatus status,
            @RequestParam(required = false) SourceStatus source,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime dateFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime dateTo
    ) {
        return fuelDeliveryService.getDeliveries(tankId, fuelTypeId, status, source, dateFrom, dateTo);
    }

    @GetMapping("/{id}")
    public FuelDeliveryResponse getDelivery(@PathVariable UUID id) {
        return fuelDeliveryService.getDelivery(id);
    }

    @PatchMapping("/{id}/status")
    public FuelDeliveryResponse changeDeliveryStatus(
            @PathVariable UUID id,
            @Valid @RequestBody ChangeDeliveryStatusRequest request
    ) {
        return fuelDeliveryService.changeDeliveryStatus(id, request.getStatus());
    }

    @PostMapping("/{id}/cancel")
    public ResponseEntity <FuelDeliveryResponse> cancelFuelDelivery(
            @PathVariable UUID id
    ) {
        return ResponseEntity.ok(
                fuelDeliveryService.cancelFuelDelivery(id));
    }

    @PostMapping("/{id}/complete")
    public ResponseEntity <FuelDeliveryResponse> completeFuelDelivery(
            @PathVariable UUID id
    ) {
        return ResponseEntity.ok(
                fuelDeliveryService.completeFuelDelivery(id));
    }
}
