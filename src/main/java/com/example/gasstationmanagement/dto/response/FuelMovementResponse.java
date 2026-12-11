package com.example.gasstationmanagement.dto.response;

import com.example.gasstationmanagement.enums.FuelMovementType;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Getter
@AllArgsConstructor
public class FuelMovementResponse {

    private UUID id;
    private UUID tankId;
    private FuelMovementType type;
    private BigDecimal volumeLiters;
    private LocalDateTime createdAt;
    private UUID sourceId;

}