package com.example.gasstationmanagement.dto.request;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@NoArgsConstructor
@Getter
@Setter
public class CreateFuelDeliveryRequest {

    @NotNull(message = "Tank id cannot be empty")
    private UUID tankId;

    @NotNull(message = "Volume of liters cannot be empty")
    @Positive(message = "Volume of liters must be greater than zero")
    @Digits(integer = 9, fraction = 3)
    private BigDecimal volumeLiters;

    @NotNull(message = "Fuel type id cannot be empty")
    private UUID fuelTypeId;

    @NotNull(message = "Price per liter cannot be empty")
    @Positive(message = "Price per liter must be greater than zero")
    @Digits(integer = 10, fraction = 2)
    private BigDecimal pricePerLiter;

    @NotNull(message = "Delivery date cannot be empty")
    private LocalDateTime expectedDeliveryAt;
}
