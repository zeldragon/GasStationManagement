package com.example.gasstationmanagement.dto.response;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.math.BigDecimal;
import java.util.UUID;

@Getter
@AllArgsConstructor
public class FuelTypeStatisticsResponse {
    private UUID fuelTypeId;
    private String fuelTypeCode;
    private String fuelTypeName;
    private BigDecimal totalDelivered;
    private BigDecimal totalSold;
    private BigDecimal currentBalance;
}
