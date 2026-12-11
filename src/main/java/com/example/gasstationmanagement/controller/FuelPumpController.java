package com.example.gasstationmanagement.controller;

import com.example.gasstationmanagement.dto.request.CreateFuelPumpRequest;
import com.example.gasstationmanagement.dto.response.FuelPumpResponse;
import com.example.gasstationmanagement.service.FuelPumpService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/pumps")
public class FuelPumpController {
    private final FuelPumpService fuelPumpService;

    public FuelPumpController(FuelPumpService fuelPumpService) {
        this.fuelPumpService = fuelPumpService;
    }

    @PostMapping
    public ResponseEntity<FuelPumpResponse> createFuelPump(
            @Valid @RequestBody CreateFuelPumpRequest request
    ) {
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(fuelPumpService.createFuelPump(request));
    }

    @GetMapping
    public List<FuelPumpResponse> findAllFuelPump(){
        return fuelPumpService.getAllFuelPumps();
    }

}

