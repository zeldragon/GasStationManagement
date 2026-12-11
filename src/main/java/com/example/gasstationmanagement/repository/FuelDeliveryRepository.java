package com.example.gasstationmanagement.repository;

import com.example.gasstationmanagement.model.FuelDelivery;
import com.example.gasstationmanagement.enums.FuelDeliveryStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface FuelDeliveryRepository extends JpaRepository<FuelDelivery, UUID>,
        JpaSpecificationExecutor<FuelDelivery> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select d from FuelDelivery d where d.id = :id")
    Optional<FuelDelivery> findByIdForUpdate(@Param("id") UUID id);

    List<FuelDelivery> findAllByFuelTank_IdOrderByCreatedAtDescIdAsc(UUID tankId);

    @Query("""
            select coalesce(sum(d.volumeLiters), 0)
            from FuelDelivery d
            where d.fuelTank.id = :tankId and d.status in :statuses
            """)
    BigDecimal sumVolumeByTankIdAndStatuses(
            @Param("tankId") UUID tankId,
            @Param("statuses") Collection<FuelDeliveryStatus> statuses
    );
}
