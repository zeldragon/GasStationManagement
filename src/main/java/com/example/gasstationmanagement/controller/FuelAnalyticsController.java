package com.example.gasstationmanagement.controller;

import com.example.gasstationmanagement.dto.response.FuelAnalyticsResponse;
import com.example.gasstationmanagement.dto.response.FuelTypeStatisticsResponse;
import com.example.gasstationmanagement.exception.InvalidRequestException;
import com.example.gasstationmanagement.service.FuelAnalyticsService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/analytics")
public class FuelAnalyticsController {
    private final FuelAnalyticsService fuelAnalyticsService;

    public FuelAnalyticsController(FuelAnalyticsService fuelAnalyticsService) {
        this.fuelAnalyticsService = fuelAnalyticsService;
    }

    @GetMapping("/fuel")
    public List<FuelAnalyticsResponse> getFuelStatistics(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateFrom,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateTo,
            @RequestParam(required = false) UUID fuelTypeId
    ) {
        return fuelAnalyticsService.getFuelStatistics(dateFrom, dateTo, fuelTypeId);
    }

    @GetMapping("/fuel-movements")
    public ResponseEntity<List<FuelTypeStatisticsResponse>> getFuelMovements(
            @RequestParam("from") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
            @RequestParam("to") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to
    ) {
        if (from.isAfter(to)) {
            throw new InvalidRequestException(
                    "INVALID_PERIOD",
                    "from must be before or equal to to"
            );
        }
        return ResponseEntity.ok(fuelAnalyticsService.getStatistics(from, to));
    }
}
