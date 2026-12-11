package com.example.gasstationmanagement.model;

import com.example.gasstationmanagement.enums.FuelMovementType;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "fuel_movement")
public class FuelMovement {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "fuel_tank_id", nullable = false)
    private FuelTank fuelTank;

    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false, length = 16)
    private FuelMovementType type;

    @Column(name = "volume_liters", nullable = false, precision = 12, scale = 3)
    private BigDecimal volumeLiters;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "source_id", nullable = false)
    private UUID sourceId;
}
