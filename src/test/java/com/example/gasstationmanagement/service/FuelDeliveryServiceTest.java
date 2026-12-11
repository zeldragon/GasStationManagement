package com.example.gasstationmanagement.service;

import com.example.gasstationmanagement.dto.request.CreateFuelDeliveryRequest;
import com.example.gasstationmanagement.dto.response.FuelDeliveryResponse;
import com.example.gasstationmanagement.enums.FuelDeliveryStatus;
import com.example.gasstationmanagement.enums.FuelMovementType;
import com.example.gasstationmanagement.enums.SourceStatus;
import com.example.gasstationmanagement.enums.TankStatus;
import com.example.gasstationmanagement.exception.BusinessException;
import com.example.gasstationmanagement.model.FuelDelivery;
import com.example.gasstationmanagement.model.FuelMovement;
import com.example.gasstationmanagement.model.FuelTank;
import com.example.gasstationmanagement.model.FuelType;
import com.example.gasstationmanagement.repository.FuelDeliveryRepository;
import com.example.gasstationmanagement.repository.FuelMovementRepository;
import com.example.gasstationmanagement.repository.FuelTankRepository;
import com.example.gasstationmanagement.repository.FuelTypeRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class FuelDeliveryServiceTest {
    private static final UUID TANK_ID = UUID.fromString("00000000-0000-0000-0000-000000000011");
    private static final UUID DELIVERY_ID = UUID.fromString("00000000-0000-0000-0000-000000000012");
    private static final UUID FUEL_TYPE_ID = UUID.fromString("00000000-0000-0000-0000-000000000013");

    private FuelDeliveryRepository fuelDeliveryRepository;
    private FuelTankRepository fuelTankRepository;
    private FuelMovementRepository fuelMovementRepository;
    private FuelTypeRepository fuelTypeRepository;
    private FuelDeliveryService service;
    private FuelTank tank;
    private FuelDelivery delivery;

    @BeforeEach
    void setUp() {
        fuelDeliveryRepository = mock(FuelDeliveryRepository.class);
        fuelTankRepository = mock(FuelTankRepository.class);
        fuelMovementRepository = mock(FuelMovementRepository.class);
        fuelTypeRepository = mock(FuelTypeRepository.class);
        service = new FuelDeliveryService(
                fuelDeliveryRepository, fuelTankRepository, fuelMovementRepository, fuelTypeRepository);

        FuelType fuelType = new FuelType();
        fuelType.setId(FUEL_TYPE_ID);

        tank = new FuelTank();
        tank.setId(TANK_ID);
        tank.setFuelType(fuelType);
        tank.setStatus(TankStatus.ACTIVE);
        tank.setMaxCapacity(new BigDecimal("1000.000"));
        tank.setCurrentTankLevel(new BigDecimal("500.000"));

        delivery = new FuelDelivery();
        delivery.setId(DELIVERY_ID);
        delivery.setFuelTank(tank);
        delivery.setFuelType(fuelType);
        delivery.setVolumeLiters(new BigDecimal("200.000"));
        delivery.setCreatedAt(LocalDateTime.now().minusMinutes(5));
        delivery.setDeliveredAt(LocalDateTime.now().minusMinutes(1));
        delivery.setStatus(FuelDeliveryStatus.DELIVERED);

        when(fuelDeliveryRepository.findByIdForUpdate(DELIVERY_ID)).thenReturn(Optional.of(delivery));
        when(fuelTankRepository.findByIdForUpdate(TANK_ID)).thenReturn(Optional.of(tank));
        when(fuelDeliveryRepository.save(any(FuelDelivery.class))).thenAnswer(invocation -> {
            FuelDelivery saved = invocation.getArgument(0);
            if (saved.getId() == null) {
                saved.setId(DELIVERY_ID);
            }
            return saved;
        });
    }

    @Test
    void creatingDeliveryDoesNotIncreaseTankLevel() {
        CreateFuelDeliveryRequest request = new CreateFuelDeliveryRequest();
        request.setTankId(TANK_ID);
        request.setFuelTypeId(FUEL_TYPE_ID);
        request.setVolumeLiters(new BigDecimal("200.001"));
        request.setPricePerLiter(new BigDecimal("48.50"));
        request.setExpectedDeliveryAt(LocalDateTime.now().plusDays(1));
        when(fuelTypeRepository.findById(FUEL_TYPE_ID)).thenReturn(Optional.of(tank.getFuelType()));
        when(fuelDeliveryRepository.sumVolumeByTankIdAndStatuses(eq(TANK_ID), anyCollection()))
                .thenReturn(BigDecimal.ZERO);

        FuelDeliveryResponse response = service.createFuelDelivery(request);

        assertEquals(FuelDeliveryStatus.CREATED, response.getStatus());
        assertEquals(FUEL_TYPE_ID, response.getFuelTypeId());
        assertEquals(SourceStatus.MANUAL, response.getSource());
        assertEquals(new BigDecimal("9700.05"), response.getTotalPrice());
        assertEquals(request.getExpectedDeliveryAt(), response.getExpectedDeliveryAt());
        assertNull(response.getDeliveredAt());
        assertNull(response.getCompletedAt());
        assertEquals(new BigDecimal("500.000"), tank.getCurrentTankLevel());
        verify(fuelMovementRepository, never()).save(any(FuelMovement.class));
    }

    @Test
    void completingDeliveryIncreasesTankLevelAndCreatesMovement() {
        FuelDeliveryResponse response = service.completeFuelDelivery(DELIVERY_ID);

        assertEquals(FuelDeliveryStatus.COMPLETED, response.getStatus());
        assertNotNull(response.getCompletedAt());
        assertTrue(response.getDeliveredAt().isBefore(response.getCompletedAt()));
        assertEquals(new BigDecimal("700.000"), tank.getCurrentTankLevel());
        ArgumentCaptor<FuelMovement> movementCaptor = ArgumentCaptor.forClass(FuelMovement.class);
        verify(fuelMovementRepository).save(movementCaptor.capture());
        FuelMovement movement = movementCaptor.getValue();
        assertEquals(FuelMovementType.DELIVERY, movement.getType());
        assertEquals(TANK_ID, movement.getFuelTank().getId());
        assertEquals(new BigDecimal("200.000"), movement.getVolumeLiters());
        assertEquals(DELIVERY_ID, movement.getSourceId());
        assertEquals(response.getCompletedAt(), movement.getCreatedAt());
    }

    @Test
    void overflowingDeliveryLeavesTankAndDeliveryUnchanged() {
        tank.setCurrentTankLevel(new BigDecimal("900.000"));

        BusinessException exception = assertThrows(
                BusinessException.class, () -> service.completeFuelDelivery(DELIVERY_ID));

        assertEquals("TANK_OVERFLOW", exception.getCode());
        assertEquals(new BigDecimal("900.000"), tank.getCurrentTankLevel());
        assertEquals(FuelDeliveryStatus.DELIVERED, delivery.getStatus());
        verify(fuelDeliveryRepository, never()).save(any(FuelDelivery.class));
        verify(fuelMovementRepository, never()).save(any(FuelMovement.class));
    }

    @Test
    void repeatedCompletionAddsFuelAndMovementOnlyOnce() {
        service.completeFuelDelivery(DELIVERY_ID);
        BusinessException exception = assertThrows(
                BusinessException.class, () -> service.completeFuelDelivery(DELIVERY_ID));

        assertEquals("INVALID_OPERATION_STATE", exception.getCode());
        assertEquals(new BigDecimal("700.000"), tank.getCurrentTankLevel());
        verify(fuelMovementRepository, times(1)).save(any(FuelMovement.class));
    }

    @Test
    void cancellingDeliveryDoesNotChangeTankOrCreateMovement() {
        delivery.setStatus(FuelDeliveryStatus.CREATED);
        delivery.setDeliveredAt(null);
        FuelDeliveryResponse response = service.cancelFuelDelivery(DELIVERY_ID);

        assertEquals(FuelDeliveryStatus.CANCELLED, response.getStatus());
        assertEquals(new BigDecimal("500.000"), tank.getCurrentTankLevel());
        verify(fuelMovementRepository, never()).save(any(FuelMovement.class));
    }

    @Test
    void cancelledDeliveryCannotBeCompleted() {
        delivery.setStatus(FuelDeliveryStatus.CREATED);
        delivery.setDeliveredAt(null);
        service.cancelFuelDelivery(DELIVERY_ID);

        BusinessException exception = assertThrows(
                BusinessException.class, () -> service.completeFuelDelivery(DELIVERY_ID));

        assertEquals("INVALID_OPERATION_STATE", exception.getCode());
        assertEquals(new BigDecimal("500.000"), tank.getCurrentTankLevel());
        verify(fuelMovementRepository, never()).save(any(FuelMovement.class));
    }
}
