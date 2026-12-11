package com.example.gasstationmanagement.service;

import com.example.gasstationmanagement.dto.request.CreateFuelingOperationRequest;
import com.example.gasstationmanagement.dto.response.FuelingOperationResponse;
import com.example.gasstationmanagement.enums.FuelTypeStatus;
import com.example.gasstationmanagement.enums.FuelMovementType;
import com.example.gasstationmanagement.enums.FuelingOperationStatus;
import com.example.gasstationmanagement.enums.PumpStatus;
import com.example.gasstationmanagement.enums.TankStatus;
import com.example.gasstationmanagement.exception.BusinessException;
import com.example.gasstationmanagement.exception.NotFoundException;
import com.example.gasstationmanagement.model.FuelPump;
import com.example.gasstationmanagement.model.FuelMovement;
import com.example.gasstationmanagement.model.FuelTank;
import com.example.gasstationmanagement.model.FuelType;
import com.example.gasstationmanagement.model.FuelingOperation;
import com.example.gasstationmanagement.repository.FuelPumpRepository;
import com.example.gasstationmanagement.repository.FuelMovementRepository;
import com.example.gasstationmanagement.repository.FuelTankRepository;
import com.example.gasstationmanagement.repository.FuelingOperationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.when;

class FuelingOperationServiceTest {

    private static final UUID PUMP_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final UUID FUEL_TYPE_ID = UUID.fromString("00000000-0000-0000-0000-000000000002");
    private static final UUID OPERATION_ID = UUID.fromString("00000000-0000-0000-0000-000000000003");
    private static final UUID TANK_ID = UUID.fromString("00000000-0000-0000-0000-000000000004");

    private FuelingOperationRepository fuelingOperationRepository;
    private FuelPumpRepository fuelPumpRepository;
    private FuelTankRepository fuelTankRepository;
    private FuelMovementRepository fuelMovementRepository;
    private FuelingOperationService service;
    private FuelType fuelType;
    private FuelPump pump;
    private FuelTank tank;

    @BeforeEach
    void setUp() {
        fuelingOperationRepository = mock(FuelingOperationRepository.class);
        fuelPumpRepository = mock(FuelPumpRepository.class);
        fuelTankRepository = mock(FuelTankRepository.class);
        fuelMovementRepository = mock(FuelMovementRepository.class);
        service = new FuelingOperationService(
                fuelingOperationRepository,
                fuelPumpRepository,
                fuelTankRepository,
                fuelMovementRepository
        );

        fuelType = new FuelType();
        fuelType.setId(FUEL_TYPE_ID);
        fuelType.setCode("AI_95");
        fuelType.setName("АИ-95");
        fuelType.setCurrentPricePerLiter(new BigDecimal("65.00"));
        fuelType.setStatus(FuelTypeStatus.ACTIVE);

        pump = new FuelPump();
        pump.setId(PUMP_ID);
        pump.setPumpNumber(1);
        pump.setFuelType(fuelType);
        pump.setStatus(PumpStatus.AVAILABLE);

        tank = new FuelTank();
        tank.setId(TANK_ID);
        tank.setFuelType(fuelType);
        tank.setMaxCapacity(new BigDecimal("2000.000"));
        tank.setCurrentTankLevel(new BigDecimal("1000.000"));
        tank.setStatus(TankStatus.ACTIVE);

        when(fuelPumpRepository.findById(PUMP_ID)).thenReturn(Optional.of(pump));
        when(fuelTankRepository.findAllByFuelType_IdAndStatus(FUEL_TYPE_ID, TankStatus.ACTIVE))
                .thenReturn(List.of(tank));
        when(fuelTankRepository.findByIdForUpdate(TANK_ID)).thenReturn(Optional.of(tank));
        when(fuelingOperationRepository.save(any(FuelingOperation.class))).thenAnswer(invocation -> {
            FuelingOperation operation = invocation.getArgument(0);
            if (operation.getId() == null) {
                operation.setId(OPERATION_ID);
            }
            return operation;
        });
    }

    @Test
    void createsFuelingOperationAndChangesPumpStatusWithoutReducingTankLevel() {
        FuelingOperationResponse response = service.createFuelingOperation(request("40.000"));

        assertEquals(FuelingOperationStatus.FUELING, response.getStatus());
        assertEquals(new BigDecimal("65.00"), response.getPricePerLiter());
        assertEquals(new BigDecimal("2600.00"), response.getTotalCost());
        assertEquals(PumpStatus.FUELING, pump.getStatus());
        assertEquals(new BigDecimal("1000.000"), tank.getCurrentTankLevel());
        assertNotNull(response.getCreatedAt());
        verify(fuelingOperationRepository).save(any(FuelingOperation.class));
        verify(fuelPumpRepository).save(pump);
    }

    @Test
    void calculatesTotalCostForFractionalLiters() {
        FuelingOperationResponse response = service.createFuelingOperation(request("1.250"));

        assertEquals(new BigDecimal("81.25"), response.getTotalCost());
    }

    @Test
    void keepsPriceSnapshotWhenCurrentFuelPriceChanges() {
        FuelingOperationResponse response = service.createFuelingOperation(request("40.000"));

        fuelType.setCurrentPricePerLiter(new BigDecimal("66.00"));

        assertEquals(new BigDecimal("65.00"), response.getPricePerLiter());
        assertEquals(new BigDecimal("2600.00"), response.getTotalCost());
    }

    @Test
    void rejectsOperationWhenFuelIsInsufficient() {
        tank.setCurrentTankLevel(new BigDecimal("20.000"));

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> service.createFuelingOperation(request("40.000"))
        );

        assertEquals("NOT_ENOUGH_FUEL", exception.getCode());
        assertEquals(PumpStatus.AVAILABLE, pump.getStatus());
        verify(fuelingOperationRepository, never()).save(any(FuelingOperation.class));
    }

    @Test
    void rejectsOperationWhenPumpIsBusy() {
        pump.setStatus(PumpStatus.FUELING);

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> service.createFuelingOperation(request("40.000"))
        );

        assertEquals("PUMP_BUSY", exception.getCode());
        verify(fuelTankRepository, never()).findAllByFuelType_IdAndStatus(
                FUEL_TYPE_ID,
                TankStatus.ACTIVE
        );
    }

    @Test
    void rejectsOperationWhenPumpIsOutOfService() {
        pump.setStatus(PumpStatus.OUT_OF_SERVICE);

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> service.createFuelingOperation(request("40.000"))
        );

        assertEquals("PUMP_OUT_OF_SERVICE", exception.getCode());
    }

    @Test
    void rejectsOperationWhenFuelTypeIsInactive() {
        fuelType.setStatus(FuelTypeStatus.INACTIVE);

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> service.createFuelingOperation(request("40.000"))
        );

        assertEquals("FUEL_TYPE_INACTIVE", exception.getCode());
    }

    @Test
    void rejectsOperationWhenThereIsNoActiveTank() {
        when(fuelTankRepository.findAllByFuelType_IdAndStatus(FUEL_TYPE_ID, TankStatus.ACTIVE))
                .thenReturn(List.of());

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> service.createFuelingOperation(request("40.000"))
        );

        assertEquals("TANK_UNAVAILABLE", exception.getCode());
    }

    @Test
    void completesOperationAndMakesPumpAvailable() {
        FuelingOperation operation = fuelingOperation("40.000", FuelingOperationStatus.FUELING);
        pump.setStatus(PumpStatus.FUELING);
        when(fuelingOperationRepository.findByIdForUpdate(OPERATION_ID)).thenReturn(Optional.of(operation));

        FuelingOperationResponse response = service.completeFuelingOperation(OPERATION_ID);

        assertEquals(FuelingOperationStatus.COMPLETED, response.getStatus());
        assertNotNull(response.getCompletedAt());
        assertEquals(PumpStatus.AVAILABLE, pump.getStatus());
    }

    @Test
    void reducesTankLevelWhenOperationIsCompleted() {
        FuelingOperation operation = fuelingOperation("40.000", FuelingOperationStatus.FUELING);
        pump.setStatus(PumpStatus.FUELING);
        when(fuelingOperationRepository.findByIdForUpdate(OPERATION_ID)).thenReturn(Optional.of(operation));

        service.completeFuelingOperation(OPERATION_ID);

        assertEquals(new BigDecimal("960.000"), tank.getCurrentTankLevel());
        verify(fuelTankRepository).save(tank);

        ArgumentCaptor<FuelMovement> movementCaptor = ArgumentCaptor.forClass(FuelMovement.class);
        verify(fuelMovementRepository).save(movementCaptor.capture());
        FuelMovement movement = movementCaptor.getValue();
        assertEquals(FuelMovementType.SALE, movement.getType());
        assertEquals(TANK_ID, movement.getFuelTank().getId());
        assertEquals(OPERATION_ID, movement.getSourceId());
        assertEquals(new BigDecimal("40.000"), movement.getVolumeLiters());
        assertNotNull(movement.getCreatedAt());
    }

    @Test
    void rejectsCompletionWhenFuelBecameInsufficient() {
        FuelingOperation operation = fuelingOperation("40.000", FuelingOperationStatus.FUELING);
        pump.setStatus(PumpStatus.FUELING);
        tank.setCurrentTankLevel(new BigDecimal("20.000"));
        when(fuelingOperationRepository.findByIdForUpdate(OPERATION_ID)).thenReturn(Optional.of(operation));

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> service.completeFuelingOperation(OPERATION_ID)
        );

        assertEquals("NOT_ENOUGH_FUEL", exception.getCode());
        assertEquals(new BigDecimal("20.000"), tank.getCurrentTankLevel());
        assertEquals(FuelingOperationStatus.FUELING, operation.getStatus());
        assertEquals(PumpStatus.FUELING, pump.getStatus());
        verify(fuelMovementRepository, never()).save(any(FuelMovement.class));
    }

    @Test
    void repeatedCompletionDoesNotDeductTwiceOrCreateSecondMovement() {
        FuelingOperation operation = fuelingOperation("40.000", FuelingOperationStatus.FUELING);
        pump.setStatus(PumpStatus.FUELING);
        when(fuelingOperationRepository.findByIdForUpdate(OPERATION_ID)).thenReturn(Optional.of(operation));

        service.completeFuelingOperation(OPERATION_ID);
        assertThrows(BusinessException.class, () -> service.completeFuelingOperation(OPERATION_ID));

        assertEquals(new BigDecimal("960.000"), tank.getCurrentTankLevel());
        verify(fuelMovementRepository, times(1)).save(any(FuelMovement.class));
    }

    @Test
    void cancelsOperationAndMakesPumpAvailable() {
        FuelingOperation operation = fuelingOperation("40.000", FuelingOperationStatus.FUELING);
        pump.setStatus(PumpStatus.FUELING);
        when(fuelingOperationRepository.findByIdForUpdate(OPERATION_ID)).thenReturn(Optional.of(operation));

        FuelingOperationResponse response = service.cancelFuelingOperation(OPERATION_ID);

        assertEquals(FuelingOperationStatus.CANCELLED, response.getStatus());
        assertEquals(PumpStatus.AVAILABLE, pump.getStatus());
        assertEquals(new BigDecimal("1000.000"), tank.getCurrentTankLevel());
        verify(fuelingOperationRepository).save(operation);
        verify(fuelPumpRepository).save(pump);
    }

    @Test
    void doesNotReduceTankLevelWhenOperationIsCancelled() {
        FuelingOperation operation = fuelingOperation("40.000", FuelingOperationStatus.FUELING);
        pump.setStatus(PumpStatus.FUELING);
        when(fuelingOperationRepository.findByIdForUpdate(OPERATION_ID)).thenReturn(Optional.of(operation));

        service.cancelFuelingOperation(OPERATION_ID);

        assertEquals(new BigDecimal("1000.000"), tank.getCurrentTankLevel());
        verify(fuelTankRepository, never()).save(any(FuelTank.class));
        verify(fuelMovementRepository, never()).save(any(FuelMovement.class));
    }

    @Test
    void rejectsRepeatedCompletion() {
        FuelingOperation operation = fuelingOperation("40.000", FuelingOperationStatus.COMPLETED);
        when(fuelingOperationRepository.findByIdForUpdate(OPERATION_ID)).thenReturn(Optional.of(operation));

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> service.completeFuelingOperation(OPERATION_ID)
        );

        assertEquals("INVALID_OPERATION_STATE", exception.getCode());
        verify(fuelTankRepository, never()).save(any(FuelTank.class));
        verify(fuelMovementRepository, never()).save(any(FuelMovement.class));
        verify(fuelingOperationRepository, never()).save(any(FuelingOperation.class));
    }

    @Test
    void rejectsRepeatedCancellation() {
        FuelingOperation operation = fuelingOperation("40.000", FuelingOperationStatus.CANCELLED);
        when(fuelingOperationRepository.findByIdForUpdate(OPERATION_ID)).thenReturn(Optional.of(operation));

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> service.cancelFuelingOperation(OPERATION_ID)
        );

        assertEquals("INVALID_OPERATION_STATE", exception.getCode());
        verify(fuelTankRepository, never()).save(any(FuelTank.class));
        verify(fuelingOperationRepository, never()).save(any(FuelingOperation.class));
    }

    @Test
    void returnsNotFoundWhenPumpDoesNotExist() {
        when(fuelPumpRepository.findById(PUMP_ID)).thenReturn(Optional.empty());

        assertThrows(
                NotFoundException.class,
                () -> service.createFuelingOperation(request("40.000"))
        );
    }

    private CreateFuelingOperationRequest request(String quantityLiters) {
        CreateFuelingOperationRequest request = new CreateFuelingOperationRequest();
        request.setPumpId(PUMP_ID);
        request.setQuantityLiters(new BigDecimal(quantityLiters));
        return request;
    }

    private FuelingOperation fuelingOperation(String quantityLiters, FuelingOperationStatus status) {
        FuelingOperation operation = new FuelingOperation();
        operation.setId(OPERATION_ID);
        operation.setFuelPump(pump);
        operation.setFuelTank(tank);
        operation.setFuelType(fuelType);
        operation.setQuantityLiters(new BigDecimal(quantityLiters));
        operation.setPricePerLiter(new BigDecimal("65.00"));
        operation.setTotalCost(new BigDecimal(quantityLiters).multiply(new BigDecimal("65.00")));
        operation.setStatus(status);
        operation.setCreatedAt(LocalDateTime.now().minusMinutes(1));
        return operation;
    }
}
