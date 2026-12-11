package com.example.gasstationmanagement.controller;

import com.example.gasstationmanagement.dto.request.ChangeFuelPriceRequest;
import com.example.gasstationmanagement.dto.request.CreateFuelTypeRequest;
import com.example.gasstationmanagement.dto.response.FuelTypeResponse;
import com.example.gasstationmanagement.service.FuelTypeService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/fuel-types")
public class FuelTypeController {
    private final FuelTypeService fuelTypeService;

    public FuelTypeController(FuelTypeService fuelTypeService){
        this.fuelTypeService = fuelTypeService;
    }

    @PostMapping
    public ResponseEntity<FuelTypeResponse> createFuelType(
            @Valid @RequestBody CreateFuelTypeRequest request
    ) {
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(fuelTypeService.createFuelType(request));
    }

    @PatchMapping("/{id}/price")
    public ResponseEntity<FuelTypeResponse> changePrice(
            @PathVariable UUID id,
            @Valid @RequestBody ChangeFuelPriceRequest request) {
        return ResponseEntity
                .ok(fuelTypeService.changePrice(id, request));
    }
}
