package com.example.gasstationmanagement.controller;

import com.example.gasstationmanagement.dto.request.CreateFuelingOperationRequest;
import com.example.gasstationmanagement.dto.response.FuelingOperationResponse;
import com.example.gasstationmanagement.service.FuelingOperationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/fueling-operations")
public class FuelingOperationController {
    private final FuelingOperationService fuelingOperationService;

    public FuelingOperationController(FuelingOperationService fuelingOperationService) {
        this.fuelingOperationService = fuelingOperationService;
    }

    @PostMapping
    public ResponseEntity<FuelingOperationResponse> createFuelingOperation(
            @Valid @RequestBody CreateFuelingOperationRequest request
    ) {
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(fuelingOperationService.createFuelingOperation(request));
    }

    @GetMapping("/{id}")
    public FuelingOperationResponse findById(@PathVariable UUID id){
        return fuelingOperationService.getFuelingOperation(id);
    }

    @PostMapping("/{id}/complete")
    public ResponseEntity<FuelingOperationResponse> completeFuelingOperation(
            @PathVariable UUID id
    ) {
        return ResponseEntity.ok(
                fuelingOperationService.completeFuelingOperation(id)
        );
    }

    @PostMapping("/{id}/cancel")
    public ResponseEntity<FuelingOperationResponse> canceledFuelingOperation(
            @PathVariable UUID id
    ) {
        return ResponseEntity.ok(
                fuelingOperationService.cancelFuelingOperation(id)
        );
    }
}