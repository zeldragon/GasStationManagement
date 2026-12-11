package com.example.gasstationmanagement.service;

import com.example.gasstationmanagement.dto.request.CreateFuelDeliveryRequest;
import com.example.gasstationmanagement.dto.response.FuelTypeStatisticsResponse;
import com.example.gasstationmanagement.enums.FuelDeliveryStatus;
import com.example.gasstationmanagement.enums.FuelMovementType;
import com.example.gasstationmanagement.enums.FuelTypeStatus;
import com.example.gasstationmanagement.enums.FuelingOperationStatus;
import com.example.gasstationmanagement.enums.PumpStatus;
import com.example.gasstationmanagement.enums.TankStatus;
import com.example.gasstationmanagement.exception.BusinessException;
import com.example.gasstationmanagement.model.FuelDelivery;
import com.example.gasstationmanagement.model.FuelMovement;
import com.example.gasstationmanagement.model.FuelPump;
import com.example.gasstationmanagement.model.FuelTank;
import com.example.gasstationmanagement.model.FuelType;
import com.example.gasstationmanagement.model.FuelingOperation;
import com.example.gasstationmanagement.repository.FuelDeliveryRepository;
import com.example.gasstationmanagement.repository.FuelMovementRepository;
import com.example.gasstationmanagement.repository.FuelPumpRepository;
import com.example.gasstationmanagement.repository.FuelTankRepository;
import com.example.gasstationmanagement.repository.FuelTypeRepository;
import com.example.gasstationmanagement.repository.FuelingOperationRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
class FuelStockIntegrationTest {
    @Autowired private FuelTypeRepository fuelTypeRepository;
    @Autowired private FuelTankRepository fuelTankRepository;
    @Autowired private FuelPumpRepository fuelPumpRepository;
    @Autowired private FuelDeliveryRepository fuelDeliveryRepository;
    @Autowired private FuelingOperationRepository fuelingOperationRepository;
    @Autowired private FuelMovementRepository fuelMovementRepository;
    @Autowired private FuelDeliveryService fuelDeliveryService;
    @Autowired private FuelingOperationService fuelingOperationService;
    @Autowired private FuelAnalyticsService fuelAnalyticsService;

    private final List<UUID> fuelTypeIds = new ArrayList<>();
    private final List<UUID> tankIds = new ArrayList<>();
    private final List<UUID> pumpIds = new ArrayList<>();
    private final List<UUID> deliveryIds = new ArrayList<>();
    private final List<UUID> operationIds = new ArrayList<>();

    @AfterEach
    void cleanUp() {
        for (UUID tankId : tankIds) {
            List<FuelMovement> movements =
                    fuelMovementRepository.findAllByFuelTank_IdOrderByCreatedAtDesc(tankId);
            fuelMovementRepository.deleteAllInBatch(movements);
        }
        fuelingOperationRepository.deleteAllByIdInBatch(operationIds);
        fuelDeliveryRepository.deleteAllByIdInBatch(deliveryIds);
        fuelPumpRepository.deleteAllByIdInBatch(pumpIds);
        fuelTankRepository.deleteAllByIdInBatch(tankIds);
        fuelTypeRepository.deleteAllByIdInBatch(fuelTypeIds);
    }

    @Test
    void completedDeliveryPersistsBalanceAndExactlyOneMovement() {
        FuelType fuelType = createFuelType();
        FuelTank tank = createTank(fuelType, "50.000", "10.000");
        FuelDelivery delivery = createDelivery(tank, "300.000");
        assertEquals(new BigDecimal("14550.00"), delivery.getTotalPrice());
        assertNull(delivery.getDeliveredAt());
        assertNull(delivery.getCompletedAt());

        fuelDeliveryService.changeDeliveryStatus(delivery.getId(), FuelDeliveryStatus.IN_TRANSIT);
        fuelDeliveryService.changeDeliveryStatus(delivery.getId(), FuelDeliveryStatus.DELIVERED);
        fuelDeliveryService.completeFuelDelivery(delivery.getId());
        assertThrows(BusinessException.class,
                () -> fuelDeliveryService.completeFuelDelivery(delivery.getId()));

        assertEquals(new BigDecimal("350.000"),
                fuelTankRepository.findById(tank.getId()).orElseThrow().getCurrentTankLevel());
        FuelDelivery completed = fuelDeliveryRepository.findById(delivery.getId()).orElseThrow();
        assertEquals(FuelDeliveryStatus.COMPLETED, completed.getStatus());
        assertNotNull(completed.getCompletedAt());
        assertNotNull(completed.getDeliveredAt());
        assertFalse(completed.getCompletedAt().isBefore(completed.getDeliveredAt()));
        List<FuelMovement> movements =
                fuelMovementRepository.findAllByFuelTank_IdOrderByCreatedAtDesc(tank.getId());
        assertEquals(1, movements.size());
        assertEquals(FuelMovementType.DELIVERY, movements.get(0).getType());
        assertEquals(delivery.getId(), movements.get(0).getSourceId());
        assertEquals(completed.getCompletedAt(), movements.get(0).getCreatedAt());
    }

    @Test
    void lowStockIncludesEqualAndBelowMinimum() {
        FuelType fuelType = createFuelType();
        FuelTank below = createTank(fuelType, "5.000", "10.000");
        FuelTank equal = createTank(fuelType, "10.000", "10.000");
        FuelTank above = createTank(fuelType, "11.000", "10.000");

        Set<UUID> lowStockIds = fuelTankRepository.findLowStockTanks().stream()
                .map(FuelTank::getId)
                .collect(Collectors.toSet());

        assertTrue(lowStockIds.contains(below.getId()));
        assertTrue(lowStockIds.contains(equal.getId()));
        assertFalse(lowStockIds.contains(above.getId()));
    }

    @Test
    void concurrentSalesCannotOverdrawTank() throws Exception {
        FuelType fuelType = createFuelType();
        FuelTank tank = createTank(fuelType, "50.000", "10.000");
        FuelingOperation first = createOperation(fuelType, tank, createPump(fuelType), "40.000");
        FuelingOperation second = createOperation(fuelType, tank, createPump(fuelType), "30.000");

        CountDownLatch start = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            Future<Boolean> firstResult = executor.submit(() -> completeWhenReleased(start, first.getId()));
            Future<Boolean> secondResult = executor.submit(() -> completeWhenReleased(start, second.getId()));
            start.countDown();

            int successful = (firstResult.get(15, TimeUnit.SECONDS) ? 1 : 0)
                    + (secondResult.get(15, TimeUnit.SECONDS) ? 1 : 0);
            assertEquals(1, successful);

            BigDecimal remaining = fuelTankRepository.findById(tank.getId())
                    .orElseThrow().getCurrentTankLevel();
            assertTrue(remaining.compareTo(BigDecimal.ZERO) >= 0);
            assertTrue(remaining.compareTo(new BigDecimal("10.000")) == 0
                    || remaining.compareTo(new BigDecimal("20.000")) == 0);
            assertEquals(1, fuelMovementRepository
                    .findAllByFuelTank_IdOrderByCreatedAtDesc(tank.getId()).size());

            long completed = List.of(first.getId(), second.getId()).stream()
                    .map(id -> fuelingOperationRepository.findById(id).orElseThrow().getStatus())
                    .filter(status -> status == FuelingOperationStatus.COMPLETED)
                    .count();
            assertEquals(1, completed);
        } finally {
            executor.shutdownNow();
        }
    }

    @Test
    void analyticsCombinesPeriodMovementsAndCurrentBalance() {
        FuelType fuelType = createFuelType();
        FuelTank tank = createTank(fuelType, "50.000", "10.000");
        LocalDateTime from = LocalDateTime.now().minusMinutes(1);
        FuelDelivery delivery = createDelivery(tank, "100.000");
        fuelDeliveryService.changeDeliveryStatus(delivery.getId(), FuelDeliveryStatus.IN_TRANSIT);
        fuelDeliveryService.changeDeliveryStatus(delivery.getId(), FuelDeliveryStatus.DELIVERED);
        fuelDeliveryService.completeFuelDelivery(delivery.getId());
        FuelingOperation operation = createOperation(fuelType, tank, createPump(fuelType), "40.000");
        fuelingOperationService.completeFuelingOperation(operation.getId());

        FuelTypeStatisticsResponse statistics = fuelAnalyticsService
                .getStatistics(from, LocalDateTime.now().plusMinutes(1))
                .stream()
                .filter(row -> row.getFuelTypeId().equals(fuelType.getId()))
                .findFirst()
                .orElseThrow();

        assertEquals(new BigDecimal("100.000"), statistics.getTotalDelivered());
        assertEquals(new BigDecimal("40.000"), statistics.getTotalSold());
        assertEquals(new BigDecimal("110.000"), statistics.getCurrentBalance());
    }

    private boolean completeWhenReleased(CountDownLatch start, UUID operationId)
            throws InterruptedException {
        start.await();
        try {
            fuelingOperationService.completeFuelingOperation(operationId);
            return true;
        } catch (BusinessException exception) {
            assertEquals("NOT_ENOUGH_FUEL", exception.getCode());
            return false;
        }
    }

    private FuelType createFuelType() {
        FuelType fuelType = new FuelType();
        fuelType.setCode("TEST_" + UUID.randomUUID().toString().substring(0, 8));
        fuelType.setName("Integration test fuel");
        fuelType.setCurrentPricePerLiter(new BigDecimal("65.00"));
        fuelType.setStatus(FuelTypeStatus.ACTIVE);
        fuelTypeRepository.saveAndFlush(fuelType);
        fuelTypeIds.add(fuelType.getId());
        return fuelType;
    }

    private FuelTank createTank(FuelType fuelType, String current, String minimum) {
        FuelTank tank = new FuelTank();
        tank.setFuelType(fuelType);
        tank.setMaxCapacity(new BigDecimal("1000.000"));
        tank.setCurrentTankLevel(new BigDecimal(current));
        tank.setMinVolumeLiters(new BigDecimal(minimum));
        tank.setStatus(TankStatus.ACTIVE);
        fuelTankRepository.saveAndFlush(tank);
        tankIds.add(tank.getId());
        return tank;
    }

    private FuelPump createPump(FuelType fuelType) {
        FuelPump pump = new FuelPump();
        pump.setPumpNumber(ThreadLocalRandom.current().nextInt(100000, Integer.MAX_VALUE));
        pump.setFuelType(fuelType);
        pump.setStatus(PumpStatus.FUELING);
        fuelPumpRepository.saveAndFlush(pump);
        pumpIds.add(pump.getId());
        return pump;
    }

    private FuelDelivery createDelivery(FuelTank tank, String volume) {
        CreateFuelDeliveryRequest request = new CreateFuelDeliveryRequest();
        request.setTankId(tank.getId());
        request.setFuelTypeId(tank.getFuelType().getId());
        request.setVolumeLiters(new BigDecimal(volume));
        request.setPricePerLiter(new BigDecimal("48.50"));
        request.setExpectedDeliveryAt(LocalDateTime.now().plusDays(1));
        UUID deliveryId = fuelDeliveryService.createFuelDelivery(request).getId();
        deliveryIds.add(deliveryId);
        return fuelDeliveryRepository.findById(deliveryId).orElseThrow();
    }

    private FuelingOperation createOperation(
            FuelType fuelType, FuelTank tank, FuelPump pump, String quantity
    ) {
        FuelingOperation operation = new FuelingOperation();
        operation.setFuelType(fuelType);
        operation.setFuelTank(tank);
        operation.setFuelPump(pump);
        operation.setQuantityLiters(new BigDecimal(quantity));
        operation.setPricePerLiter(new BigDecimal("65.00"));
        operation.setTotalCost(new BigDecimal(quantity).multiply(new BigDecimal("65.00")));
        operation.setStatus(FuelingOperationStatus.FUELING);
        operation.setCreatedAt(LocalDateTime.now());
        fuelingOperationRepository.saveAndFlush(operation);
        operationIds.add(operation.getId());
        return operation;
    }
}
