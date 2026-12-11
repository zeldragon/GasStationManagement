package com.example.gasstationmanagement.dto.response;

import com.example.gasstationmanagement.enums.PumpStatus;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.UUID;

@Getter
@AllArgsConstructor
public class FuelPumpResponse {

    private UUID id;
    private  int pumpNumber;
    private FuelTypeInfoResponse fuelType;
    private PumpStatus status;
}
