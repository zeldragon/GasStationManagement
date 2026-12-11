package com.example.gasstationmanagement.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.UUID;

@NoArgsConstructor
@Getter
@Setter
public class CreateFuelingOperationRequest {

    @NotNull(message = "Pump id cannot be empty")
    private UUID pumpId;

    @NotNull(message = "Quantity of liters cannot be empty")
    @Positive(message = "Quantity of liters must be greater than zero")
    private BigDecimal quantityLiters;
}
