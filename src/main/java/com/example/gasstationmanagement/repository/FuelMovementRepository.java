package com.example.gasstationmanagement.repository;

import com.example.gasstationmanagement.model.FuelMovement;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public interface FuelMovementRepository extends JpaRepository<FuelMovement, UUID> {
    List<FuelMovement> findAllByFuelTank_IdOrderByCreatedAtDesc(UUID tankId);

    List<FuelMovement> findAllByCreatedAtBetween(LocalDateTime from, LocalDateTime to);
}
