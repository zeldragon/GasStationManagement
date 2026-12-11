package com.example.gasstationmanagement.repository;

import com.example.gasstationmanagement.model.FuelingOperation;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface FuelingOperationRepository extends JpaRepository<FuelingOperation, UUID> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select o from FuelingOperation o where o.id = :id")
    Optional<FuelingOperation> findByIdForUpdate(@Param("id") UUID id);
}