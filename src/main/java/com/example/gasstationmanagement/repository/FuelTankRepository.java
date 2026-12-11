package com.example.gasstationmanagement.repository;

import com.example.gasstationmanagement.enums.TankStatus;
import com.example.gasstationmanagement.model.FuelTank;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface FuelTankRepository extends JpaRepository<FuelTank, UUID> {

    List<FuelTank> findAllByFuelType_IdAndStatus(UUID fuelTypeId, TankStatus status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from FuelTank t where t.id = :id")
    Optional<FuelTank> findByIdForUpdate(@Param("id") UUID id);

    @Query("select t from FuelTank t where t.currentTankLevel <= t.minVolumeLiters")
    List<FuelTank> findLowStockTanks();

    @Query("""
            select t from FuelTank t
            where t.currentTankLevel * 100 < t.maxCapacity * t.replenishmentThresholdPercent
            order by t.id
            """)
    List<FuelTank> findTanksBelowReplenishmentThreshold();

    @Query("""
            select t.id from FuelTank t
            where t.autoReplenishmentEnabled = true and t.status = :status
              and t.currentTankLevel * 100 < t.maxCapacity * t.replenishmentThresholdPercent
            order by t.id
            """)
    List<UUID> findReplenishmentCandidates(@Param("status") TankStatus status);
}
