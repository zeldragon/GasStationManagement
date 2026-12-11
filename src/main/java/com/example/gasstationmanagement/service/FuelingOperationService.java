package com.example.gasstationmanagement.service;

import com.example.gasstationmanagement.dto.request.CreateFuelingOperationRequest;
import com.example.gasstationmanagement.dto.response.FuelingOperationResponse;
import com.example.gasstationmanagement.enums.*;
import com.example.gasstationmanagement.exception.BusinessException;
import com.example.gasstationmanagement.exception.NotFoundException;
import com.example.gasstationmanagement.model.*;
import com.example.gasstationmanagement.repository.FuelMovementRepository;
import com.example.gasstationmanagement.repository.FuelPumpRepository;
import com.example.gasstationmanagement.repository.FuelTankRepository;
import com.example.gasstationmanagement.repository.FuelingOperationRepository;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
public class FuelingOperationService {
    private final FuelingOperationRepository fuelingOperationRepository;
    private final FuelPumpRepository fuelPumpRepository;
    private final FuelTankRepository fuelTankRepository;
    private final FuelMovementRepository fuelMovementRepository;

    public FuelingOperationService(
            FuelingOperationRepository fuelingOperationRepository,
            FuelPumpRepository fuelPumpRepository,
            FuelTankRepository fuelTankRepository,
            FuelMovementRepository fuelMovementRepository
    ) {
        this.fuelingOperationRepository = fuelingOperationRepository;
        this.fuelPumpRepository = fuelPumpRepository;
        this.fuelTankRepository = fuelTankRepository;
        this.fuelMovementRepository = fuelMovementRepository;
    }

    @Transactional
    public FuelingOperationResponse createFuelingOperation(CreateFuelingOperationRequest request) {
        FuelPump pump = findPump(request.getPumpId());
        validatePumpAndFuelType(pump);

        FuelType fuelType = pump.getFuelType();
        List<FuelTank> activeTanks = findActiveTanks(fuelType);
        FuelTank tank = findTank(activeTanks, request.getQuantityLiters());

        BigDecimal pricePerLiter = fuelType.getCurrentPricePerLiter();
        BigDecimal totalCost = calculateTotalCost(request.getQuantityLiters(), pricePerLiter);

        FuelingOperation operation = buildOperation(
                pump,
                tank,
                fuelType,
                request.getQuantityLiters(),
                pricePerLiter,
                totalCost
        );

        pump.setStatus(PumpStatus.FUELING);

        FuelingOperation savedOperation = fuelingOperationRepository.save(operation);
        fuelPumpRepository.save(pump);

        return toResponse(savedOperation);
    }

    public FuelingOperationResponse getFuelingOperation(UUID id) {
        return toResponse(findOperation(id));
    }

    @Transactional
    public FuelingOperationResponse completeFuelingOperation(UUID id) {

        FuelingOperation operation = fuelingOperationRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new NotFoundException(
                        "Fueling operation not found with id: " + id
                ));

        if (operation.getStatus() != FuelingOperationStatus.FUELING) {
            throw new BusinessException(
                    "INVALID_OPERATION_STATE",
                    "Only a fueling operation can be completed"
            );
        }

        FuelTank tank = fuelTankRepository.findByIdForUpdate(operation.getFuelTank().getId())
                .orElseThrow(() -> new NotFoundException(
                        "Fuel tank not found with id: " + operation.getFuelTank().getId()
                ));

        if (tank.getStatus() != TankStatus.ACTIVE) {
            throw new BusinessException(
                    "TANK_UNAVAILABLE",
                    "Selected tank is not active"
            );
        }

        if (tank.getCurrentTankLevel().compareTo(operation.getQuantityLiters()) < 0) {
            throw new BusinessException(
                    "NOT_ENOUGH_FUEL",
                    "Insufficient fuel"
            );
        }

        FuelMovement fuelMovement = new FuelMovement();
        fuelMovement.setFuelTank(tank);
        fuelMovement.setType(FuelMovementType.SALE);
        fuelMovement.setVolumeLiters(operation.getQuantityLiters());
        fuelMovement.setCreatedAt(LocalDateTime.now());
        fuelMovement.setSourceId(operation.getId());

        tank.setCurrentTankLevel(
                tank.getCurrentTankLevel().subtract(operation.getQuantityLiters())
        );
        operation.setStatus(FuelingOperationStatus.COMPLETED);
        operation.setCompletedAt(LocalDateTime.now());

        FuelPump pump = operation.getFuelPump();
        pump.setStatus(PumpStatus.AVAILABLE);

        fuelMovementRepository.save(fuelMovement);
        fuelTankRepository.save(tank);
        fuelPumpRepository.save(pump);
        FuelingOperation savedOperation = fuelingOperationRepository.save(operation);

        return toResponse(savedOperation);
    }

    @Transactional
    public FuelingOperationResponse cancelFuelingOperation(UUID id) {

        FuelingOperation operation = fuelingOperationRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new NotFoundException(
                        "Fueling operation not found with id: " + id
                ));


        if (operation.getStatus() != FuelingOperationStatus.FUELING) {
            throw new BusinessException(
                    "INVALID_OPERATION_STATE",
                    "Only a fueling operation can be cancelled"
            );
        }

        operation.setStatus(FuelingOperationStatus.CANCELLED);

        FuelPump pump = operation.getFuelPump();

        pump.setStatus(PumpStatus.AVAILABLE);

        FuelingOperation savedOperation = fuelingOperationRepository.save(operation);
        fuelPumpRepository.save(pump);

        return toResponse(savedOperation);
    }

    private FuelTank findTank(
            List<FuelTank> tanks,
            BigDecimal requestedQuantity
    ) {
        for (FuelTank tank : tanks) {
            if (tank.getCurrentTankLevel().compareTo(requestedQuantity) >= 0) {
                return tank;
            }
        }

        throw new BusinessException("NOT_ENOUGH_FUEL", "Not enough fuel");
    }

    private FuelPump findPump(UUID pumpId) {
        return fuelPumpRepository.findById(pumpId)
                .orElseThrow(() -> new NotFoundException(
                        "Fuel pump not found with id: " + pumpId
                ));
    }

    private FuelingOperation findOperation(UUID id) {
        return fuelingOperationRepository.findById(id)
                .orElseThrow(() -> new NotFoundException(
                        "Fueling operation not found with id: " + id
                ));
    }

    private void validatePumpAndFuelType(FuelPump pump) {
        if (pump.getStatus() == PumpStatus.FUELING) {
            throw new BusinessException("PUMP_BUSY", "Pump is already fueling");
        }

        if (pump.getStatus() == PumpStatus.OUT_OF_SERVICE) {
            throw new BusinessException("PUMP_OUT_OF_SERVICE", "Pump is out of service");
        }

        if (pump.getFuelType().getStatus() == FuelTypeStatus.INACTIVE) {
            throw new BusinessException("FUEL_TYPE_INACTIVE", "Fuel type is inactive");
        }
    }

    private List<FuelTank> findActiveTanks(FuelType fuelType) {
        List<FuelTank> tanks = fuelTankRepository
                .findAllByFuelType_IdAndStatus(fuelType.getId(), TankStatus.ACTIVE);

        if (tanks.isEmpty()) {
            throw new BusinessException("TANK_UNAVAILABLE", "No active tank found for fuel type");
        }

        return tanks;
    }

    private BigDecimal calculateTotalCost(BigDecimal quantityLiters, BigDecimal pricePerLiter) {
        return quantityLiters.multiply(pricePerLiter).setScale(2, RoundingMode.HALF_UP);
    }

    private FuelingOperation buildOperation(
            FuelPump pump,
            FuelTank fuelTank,
            FuelType fuelType,
            BigDecimal quantityLiters,
            BigDecimal pricePerLiter,
            BigDecimal totalCost
    ) {
        FuelingOperation operation = new FuelingOperation();
        operation.setFuelPump(pump);
        operation.setFuelTank(fuelTank);
        operation.setFuelType(fuelType);
        operation.setQuantityLiters(quantityLiters);
        operation.setPricePerLiter(pricePerLiter);
        operation.setTotalCost(totalCost);
        operation.setStatus(FuelingOperationStatus.FUELING);
        operation.setCreatedAt(LocalDateTime.now());
        operation.setCompletedAt(null);
        return operation;
    }

    private FuelingOperationResponse toResponse(FuelingOperation operation) {
        return new FuelingOperationResponse(
                operation.getId(),
                operation.getFuelPump().getId(),
                operation.getFuelTank().getId(),
                operation.getFuelType().getId(),
                operation.getQuantityLiters(),
                operation.getPricePerLiter(),
                operation.getTotalCost(),
                operation.getStatus(),
                operation.getCreatedAt(),
                operation.getCompletedAt()
        );
    }
}