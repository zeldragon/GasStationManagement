package com.example.gasstationmanagement.dto.response;

import com.example.gasstationmanagement.enums.FuelingOperationStatus;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Getter
@AllArgsConstructor
public class FuelingOperationResponse {

    private UUID id;
    private UUID pumpId;
    private UUID fuelTankId;
    private UUID fuelTypeId;
    private BigDecimal quantityLiters;
    private BigDecimal pricePerLiter;
    private BigDecimal totalCost;
    private FuelingOperationStatus status;
    private LocalDateTime createdAt;
    private LocalDateTime completedAt;
}
