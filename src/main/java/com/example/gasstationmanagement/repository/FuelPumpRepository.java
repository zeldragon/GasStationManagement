package com.example.gasstationmanagement.repository;

import com.example.gasstationmanagement.model.FuelPump;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface FuelPumpRepository extends JpaRepository<FuelPump, UUID> {
    boolean existsByPumpNumber(Integer pumpNumber);
}
