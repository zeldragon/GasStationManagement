package com.example.gasstationmanagement.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.UUID;

@NoArgsConstructor
@Getter
@Setter
public class CreateFuelTankRequest {

    @NotNull(message = "Fuel type id cannot be empty")
    private UUID fuelTypeId;

    @NotNull(message = "Max capacity cannot be empty")
    @Positive(message = "Max capacity must be greater than zero")
    private BigDecimal maxCapacity;

    @NotNull(message = "Tank level cannot be empty")
    @PositiveOrZero(message = "Tank level must be greater than or equal to zero")
    private BigDecimal currentTankLevel;

    @NotNull(message = "Minimum volume cannot be empty")
    @PositiveOrZero(message = "Minimum volume must be greater than or equal to zero")
    private BigDecimal minVolumeLiters;

}
