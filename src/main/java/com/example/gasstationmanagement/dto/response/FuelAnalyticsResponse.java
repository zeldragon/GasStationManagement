package com.example.gasstationmanagement.dto.response;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.math.BigDecimal;
import java.util.UUID;

@Getter
@AllArgsConstructor
public class FuelAnalyticsResponse {
    private UUID fuelTypeId;
    private String fuelTypeCode;
    private String fuelTypeName;
    private BigDecimal soldVolumeLiters;
    private BigDecimal revenue;
    private BigDecimal receivedVolumeLiters;
    private BigDecimal purchaseCost;
    private long pendingDeliveries;
    private BigDecimal averageDailySoldVolumeLiters;
    private long deliveredWithoutPrice;
}
