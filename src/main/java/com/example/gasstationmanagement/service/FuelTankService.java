package com.example.gasstationmanagement.service;

import com.example.gasstationmanagement.dto.request.CreateFuelTankRequest;
import com.example.gasstationmanagement.dto.request.ReplenishmentSettingsRequest;
import com.example.gasstationmanagement.dto.response.FuelMovementResponse;
import com.example.gasstationmanagement.dto.response.FuelTankResponse;
import com.example.gasstationmanagement.dto.response.FuelTypeInfoResponse;
import com.example.gasstationmanagement.enums.TankStatus;
import com.example.gasstationmanagement.exception.InvalidRequestException;
import com.example.gasstationmanagement.exception.NotFoundException;
import com.example.gasstationmanagement.model.FuelMovement;
import com.example.gasstationmanagement.model.FuelTank;
import com.example.gasstationmanagement.model.FuelType;
import com.example.gasstationmanagement.repository.FuelMovementRepository;
import com.example.gasstationmanagement.repository.FuelTankRepository;
import com.example.gasstationmanagement.repository.FuelTypeRepository;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;


import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.UUID;


@Service
public class FuelTankService {
    private final FuelTankRepository fuelTankRepository;
    private final FuelTypeRepository fuelTypeRepository;
    private final FuelMovementRepository fuelMovementRepository;

    public FuelTankService(
            FuelTankRepository fuelTankRepository,
            FuelTypeRepository fuelTypeRepository,
            FuelMovementRepository fuelMovementRepository
    ) {
        this.fuelTankRepository = fuelTankRepository;
        this.fuelTypeRepository = fuelTypeRepository;
        this.fuelMovementRepository = fuelMovementRepository;
    }

    @Transactional
    public FuelTankResponse createFuelTank(CreateFuelTankRequest request){

        if(request.getCurrentTankLevel().compareTo(request.getMaxCapacity()) > 0){
            throw new InvalidRequestException(
                    "INVALID_TANK_LEVEL",
                    "The current fuel level cannot exceed the tank capacity"
            );
        }

        if (request.getMinVolumeLiters().compareTo(request.getMaxCapacity()) > 0) {
            throw new InvalidRequestException(
                    "INVALID_MIN_VOLUME",
                    "Minimum volume cannot exceed tank capacity"
            );
        }

        FuelType fuelType = fuelTypeRepository.findById(request.getFuelTypeId())
                .orElseThrow(() -> new NotFoundException(
                        "Fuel type not found with id: " + request.getFuelTypeId()
                ));

        FuelTank fuelTank = new FuelTank();
        fuelTank.setFuelType(fuelType);
        fuelTank.setMaxCapacity(request.getMaxCapacity());
        fuelTank.setCurrentTankLevel(request.getCurrentTankLevel());
        fuelTank.setMinVolumeLiters(request.getMinVolumeLiters());
        fuelTank.setStatus(TankStatus.ACTIVE);

        return toResponse(fuelTankRepository.save(fuelTank));

    }

    @Transactional
    public List<FuelTankResponse> getAllFuelTanks() {
        return fuelTankRepository.findAll()
                .stream()
                .map(fuelTank -> toResponse(fuelTank))
                .toList();
    }

    @Transactional
    public List<FuelMovementResponse> getFuelMovementHistory(UUID tankId){

        fuelTankRepository.findById(tankId)
                .orElseThrow(() -> new NotFoundException(
                        "Fuel tank not found with id: " + tankId
                ));

        List<FuelMovement> movements =
                fuelMovementRepository.findAllByFuelTank_IdOrderByCreatedAtDesc(tankId);

        return movements.stream()
                .map(movement -> new FuelMovementResponse(
                        movement.getId(),
                        movement.getFuelTank().getId(),
                        movement.getType(),
                        movement.getVolumeLiters(),
                        movement.getCreatedAt(),
                        movement.getSourceId()
                ))
                .toList();
    }

    @Transactional
    public List<FuelTankResponse> getLowStockTanks(){
        return fuelTankRepository.findLowStockTanks()
                .stream()
                .map(fuelTank -> toResponse(fuelTank))
                .toList();
    }

    @Transactional
    public List<FuelTankResponse> getTanksBelowReplenishmentThreshold() {
        return fuelTankRepository.findTanksBelowReplenishmentThreshold().stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public FuelTankResponse updateReplenishmentSettings(UUID tankId, ReplenishmentSettingsRequest request) {
        FuelTank tank = fuelTankRepository.findByIdForUpdate(tankId)
                .orElseThrow(() -> new NotFoundException("Fuel tank not found with id: " + tankId));

        BigDecimal threshold = request.getReplenishmentThresholdPercent() == null
                ? tank.getReplenishmentThresholdPercent() : request.getReplenishmentThresholdPercent();
        BigDecimal target = request.getTargetFillPercent() == null
                ? tank.getTargetFillPercent() : request.getTargetFillPercent();
        if (target.compareTo(threshold) <= 0) {
            throw new InvalidRequestException("INVALID_REPLENISHMENT_SETTINGS",
                    "Target fill percent must be greater than the replenishment threshold");
        }

        tank.setReplenishmentThresholdPercent(threshold);
        tank.setTargetFillPercent(target);
        if (request.getAutoReplenishmentEnabled() != null) {
            tank.setAutoReplenishmentEnabled(request.getAutoReplenishmentEnabled());
        }
        return toResponse(tank);
    }

    private FuelTankResponse toResponse(FuelTank fuelTank) {
        FuelType fuelType = fuelTank.getFuelType();

        FuelTypeInfoResponse fuelTypeResponse = new FuelTypeInfoResponse(
                fuelType.getId(),
                fuelType.getCode(),
                fuelType.getName()
        );

        BigDecimal fillPercentage = fuelTank.getCurrentTankLevel()
                .multiply(BigDecimal.valueOf(100))
                .divide(fuelTank.getMaxCapacity(), 2, RoundingMode.HALF_UP);

        return new FuelTankResponse(
                fuelTank.getId(),
                fuelTypeResponse,
                fuelTank.getMaxCapacity(),
                fuelTank.getCurrentTankLevel(),
                fillPercentage,
                fuelTank.getMinVolumeLiters(),
                fuelTank.getStatus(),
                fuelTank.isAutoReplenishmentEnabled(),
                fuelTank.getReplenishmentThresholdPercent(),
                fuelTank.getTargetFillPercent()
        );
    }

}
