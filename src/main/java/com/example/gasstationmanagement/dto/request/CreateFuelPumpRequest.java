package com.example.gasstationmanagement.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
public class CreateFuelPumpRequest {

    @NotNull(message = "Pump number cannot be empty")
    @Positive(message = "Pump number must be greater than zero")
    private Integer pumpNumber;

    @NotNull(message = "Fuel type id cannot be empty")
    private UUID fuelTypeId;
}
