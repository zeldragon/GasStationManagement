package com.example.gasstationmanagement.dto.request;

import com.example.gasstationmanagement.enums.FuelDeliveryStatus;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ChangeDeliveryStatusRequest {
    @NotNull(message = "Delivery status cannot be empty")
    private FuelDeliveryStatus status;
}
