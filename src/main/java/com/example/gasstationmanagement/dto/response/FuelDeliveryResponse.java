package com.example.gasstationmanagement.dto.response;

import com.example.gasstationmanagement.enums.FuelDeliveryStatus;
import com.example.gasstationmanagement.enums.SourceStatus;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Getter
@AllArgsConstructor
public class FuelDeliveryResponse {

    private UUID id;
    private UUID tankId;
    private UUID fuelTypeId;
    private BigDecimal pricePerLiter;
    private BigDecimal totalPrice;
    private SourceStatus source;
    private LocalDateTime expectedDeliveryAt;
    private BigDecimal volumeLiters;
    private LocalDateTime deliveredAt;
    private FuelDeliveryStatus status;
    private LocalDateTime createdAt;
    private LocalDateTime completedAt;
}
