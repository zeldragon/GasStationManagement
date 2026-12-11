package com.example.gasstationmanagement.repository;

import com.example.gasstationmanagement.model.FuelType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface FuelTypeRepository extends JpaRepository<FuelType, UUID> {
    boolean existsByCode(String code);
}
