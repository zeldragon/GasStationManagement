package com.example.gasstationmanagement.dto.response;

import com.example.gasstationmanagement.enums.TankStatus;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.math.BigDecimal;
import java.util.UUID;

@Getter
@AllArgsConstructor
public class FuelTankResponse {

    private UUID id;
    private FuelTypeInfoResponse fuelType;
    private BigDecimal maxCapacity;
    private BigDecimal currentTankLevel;
    private BigDecimal fillPercentage;
    private BigDecimal minVolumeLiters;
    private TankStatus status;
    private boolean autoReplenishmentEnabled;
    private BigDecimal replenishmentThresholdPercent;
    private BigDecimal targetFillPercent;
}
