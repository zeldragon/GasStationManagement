package com.example.gasstationmanagement.model;

import com.example.gasstationmanagement.enums.TankStatus;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "fuel_tank")
public class FuelTank {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "fuel_type_id", nullable = false)
    private FuelType fuelType;

    @Column(name = "max_capacity", nullable = false, precision = 12, scale = 3)
    private BigDecimal maxCapacity;

    @Column(name = "current_tank_level", nullable = false, precision = 12, scale = 3)
    private BigDecimal currentTankLevel;

    @Column(name = "min_volume_liters", nullable = false, precision = 12, scale = 3)
    private BigDecimal minVolumeLiters;

    @Column(name = "auto_replenishment_enabled", nullable = false)
    private boolean autoReplenishmentEnabled;

    @Column(name = "replenishment_threshold_percent", nullable = false, precision = 5, scale = 2)
    private BigDecimal replenishmentThresholdPercent = new BigDecimal("20.00");

    @Column(name = "target_fill_percent", nullable = false, precision = 5, scale = 2)
    private BigDecimal targetFillPercent = new BigDecimal("90.00");

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 16)
    private TankStatus status;
}
