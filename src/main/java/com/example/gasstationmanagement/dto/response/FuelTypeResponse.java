package com.example.gasstationmanagement.dto.response;

import com.example.gasstationmanagement.enums.FuelTypeStatus;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.math.BigDecimal;
import java.util.UUID;

@Getter
@AllArgsConstructor
public class FuelTypeResponse {

    private UUID id;
    private String code;
    private String name;
    private BigDecimal currentPricePerLiter;
    private FuelTypeStatus status;
}
