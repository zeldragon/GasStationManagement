package com.example.gasstationmanagement.controller;

import com.example.gasstationmanagement.dto.request.CreateFuelTankRequest;
import com.example.gasstationmanagement.dto.response.FuelMovementResponse;
import com.example.gasstationmanagement.dto.response.FuelTankResponse;
import com.example.gasstationmanagement.service.FuelTankService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/fuel-tanks")
public class FuelTankController {
    private final FuelTankService fuelTankService;

    public FuelTankController(FuelTankService fuelTankService){
        this.fuelTankService = fuelTankService;
    }

    @PostMapping
    public ResponseEntity<FuelTankResponse> createFuelTank(
            @Valid @RequestBody CreateFuelTankRequest request
    ) {
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(fuelTankService.createFuelTank(request));
    }

    @GetMapping
    public List<FuelTankResponse> findAllFuelTank(){
        return fuelTankService.getAllFuelTanks();
    }

    @GetMapping("/low-stock")
    public List<FuelTankResponse> getLowStockTanks(){
        return fuelTankService.getLowStockTanks();
    }

    @GetMapping("/{id}/movements")
    public List<FuelMovementResponse> tankHistory(
            @PathVariable UUID id
    ) {
        return fuelTankService.getFuelMovementHistory(id);
    }


}
