package com.example.gasstationmanagement.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@NoArgsConstructor
@Getter
@Setter
public class ChangeFuelPriceRequest {

    @NotNull(message = "Price cannot be empty")
    @Positive(message = "Price must be greater than zero")
    private BigDecimal currentPricePerLiter;
}
