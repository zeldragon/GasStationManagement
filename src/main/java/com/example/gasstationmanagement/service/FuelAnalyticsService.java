package com.example.gasstationmanagement.service;

import com.example.gasstationmanagement.dto.response.FuelAnalyticsResponse;
import com.example.gasstationmanagement.dto.response.FuelTypeStatisticsResponse;
import com.example.gasstationmanagement.exception.InvalidRequestException;
import com.example.gasstationmanagement.model.FuelMovement;
import com.example.gasstationmanagement.model.FuelTank;
import com.example.gasstationmanagement.model.FuelType;
import com.example.gasstationmanagement.repository.FuelAnalyticsRepository;
import com.example.gasstationmanagement.repository.FuelMovementRepository;
import com.example.gasstationmanagement.repository.FuelTankRepository;
import com.example.gasstationmanagement.repository.FuelTypeRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class FuelAnalyticsService {
    private static final BigDecimal ZERO_LITERS = new BigDecimal("0.000");

    private final FuelMovementRepository fuelMovementRepository;
    private final FuelTankRepository fuelTankRepository;
    private final FuelTypeRepository fuelTypeRepository;
    private final FuelAnalyticsRepository fuelAnalyticsRepository;

    public FuelAnalyticsService(
            FuelMovementRepository fuelMovementRepository,
            FuelTankRepository fuelTankRepository,
            FuelTypeRepository fuelTypeRepository,
            FuelAnalyticsRepository fuelAnalyticsRepository
    ) {
        this.fuelMovementRepository = fuelMovementRepository;
        this.fuelTankRepository = fuelTankRepository;
        this.fuelTypeRepository = fuelTypeRepository;
        this.fuelAnalyticsRepository = fuelAnalyticsRepository;
    }

    @Transactional(readOnly = true)
    public List<FuelAnalyticsResponse> getFuelStatistics(LocalDate dateFrom, LocalDate dateTo, UUID fuelTypeId) {
        if (dateFrom.isAfter(dateTo)) {
            throw new InvalidRequestException("INVALID_PERIOD", "dateFrom must be before or equal to dateTo");
        }
        return fuelAnalyticsRepository.getStatistics(dateFrom, dateTo, fuelTypeId);
    }

    @Transactional(readOnly = true)
    public List<FuelTypeStatisticsResponse> getStatistics(LocalDateTime from, LocalDateTime to) {
        Map<UUID, BigDecimal> deliveredByFuelType = new HashMap<>();
        Map<UUID, BigDecimal> soldByFuelType = new HashMap<>();
        Map<UUID, BigDecimal> balanceByFuelType = new HashMap<>();

        for (FuelMovement movement : fuelMovementRepository.findAllByCreatedAtBetween(from, to)) {
            UUID fuelTypeId = movement.getFuelTank().getFuelType().getId();
            switch (movement.getType()) {
                case DELIVERY -> deliveredByFuelType.merge(
                        fuelTypeId, movement.getVolumeLiters(), BigDecimal::add);
                case SALE -> soldByFuelType.merge(
                        fuelTypeId, movement.getVolumeLiters(), BigDecimal::add);
            }
        }

        for (FuelTank tank : fuelTankRepository.findAll()) {
            UUID fuelTypeId = tank.getFuelType().getId();
            balanceByFuelType.merge(fuelTypeId, tank.getCurrentTankLevel(), BigDecimal::add);
        }

        return fuelTypeRepository.findAll().stream()
                .sorted(Comparator.comparing(FuelType::getCode))
                .map(fuelType -> {
                    UUID fuelTypeId = fuelType.getId();
                    return new FuelTypeStatisticsResponse(
                            fuelTypeId,
                            fuelType.getCode(),
                            fuelType.getName(),
                            deliveredByFuelType.getOrDefault(fuelTypeId, ZERO_LITERS),
                            soldByFuelType.getOrDefault(fuelTypeId, ZERO_LITERS),
                            balanceByFuelType.getOrDefault(fuelTypeId, ZERO_LITERS)
                    );
                })
                .toList();
    }
}
