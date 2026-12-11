package com.example.gasstationmanagement.dto.response;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.UUID;

@Getter
@AllArgsConstructor
public class FuelTypeInfoResponse {
    private UUID id;
    private String code;
    private String name;
}
