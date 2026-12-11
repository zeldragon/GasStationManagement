package com.example.gasstationmanagement.service;

import com.example.gasstationmanagement.dto.request.CreateFuelDeliveryRequest;
import com.example.gasstationmanagement.dto.response.FuelDeliveryResponse;
import com.example.gasstationmanagement.enums.FuelDeliveryStatus;
import com.example.gasstationmanagement.enums.FuelMovementType;
import com.example.gasstationmanagement.enums.SourceStatus;
import com.example.gasstationmanagement.enums.TankStatus;
import com.example.gasstationmanagement.exception.BusinessException;
import com.example.gasstationmanagement.exception.InvalidRequestException;
import com.example.gasstationmanagement.exception.NotFoundException;
import com.example.gasstationmanagement.model.FuelDelivery;
import com.example.gasstationmanagement.model.FuelMovement;
import com.example.gasstationmanagement.model.FuelTank;
import com.example.gasstationmanagement.model.FuelType;
import com.example.gasstationmanagement.repository.FuelDeliveryRepository;
import com.example.gasstationmanagement.repository.FuelMovementRepository;
import com.example.gasstationmanagement.repository.FuelTankRepository;
import com.example.gasstationmanagement.repository.FuelTypeRepository;
import jakarta.persistence.criteria.Predicate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class FuelDeliveryService {
    private static final Logger log = LoggerFactory.getLogger(FuelDeliveryService.class);
    private static final List<FuelDeliveryStatus> PENDING_STATUSES = List.of(
            FuelDeliveryStatus.CREATED, FuelDeliveryStatus.IN_TRANSIT, FuelDeliveryStatus.DELIVERED);

    private final FuelDeliveryRepository fuelDeliveryRepository;
    private final FuelTankRepository fuelTankRepository;
    private final FuelMovementRepository fuelMovementRepository;
    private final FuelTypeRepository fuelTypeRepository;

    public FuelDeliveryService(
            FuelDeliveryRepository fuelDeliveryRepository,
            FuelTankRepository fuelTankRepository,
            FuelMovementRepository fuelMovementRepository,
            FuelTypeRepository fuelTypeRepository
    ) {
        this.fuelDeliveryRepository = fuelDeliveryRepository;
        this.fuelTankRepository = fuelTankRepository;
        this.fuelMovementRepository = fuelMovementRepository;
        this.fuelTypeRepository = fuelTypeRepository;
    }

    @Transactional
    public FuelDeliveryResponse createFuelDelivery(CreateFuelDeliveryRequest request) {
        FuelTank fuelTank = lockTank(request.getTankId());

        FuelType fuelType = fuelTypeRepository.findById(request.getFuelTypeId())
                .orElseThrow(() -> new NotFoundException(
                        "Fuel type not found with id: " + request.getFuelTypeId()
                ));

        if (!fuelTank.getFuelType().getId().equals(fuelType.getId())) {
            throw new BusinessException(
                    "FUEL_TYPE_MISMATCH",
                    "Fuel type does not match the tank"
            );
        }


        BigDecimal reservedVolume = fuelTank.getCurrentTankLevel().add(getPendingVolume(fuelTank.getId()));
        if (reservedVolume.add(request.getVolumeLiters()).compareTo(fuelTank.getMaxCapacity()) > 0) {
            throw new BusinessException("TANK_OVERFLOW",
                    "Delivery volume exceeds available capacity after pending deliveries");
        }

        return toResponse(saveDelivery(fuelTank, fuelType, request.getVolumeLiters(),
                request.getPricePerLiter(), SourceStatus.MANUAL, request.getExpectedDeliveryAt()));
    }

    @Transactional
    public boolean replenishTank(UUID tankId, Duration deliveryDelay) {
        FuelTank tank = lockTank(tankId);
        BigDecimal threshold = tank.getMaxCapacity()
                .multiply(tank.getReplenishmentThresholdPercent()).movePointLeft(2);
        if (!tank.isAutoReplenishmentEnabled() || tank.getStatus() != TankStatus.ACTIVE
                || tank.getCurrentTankLevel().compareTo(threshold) >= 0) {
            return false;
        }

        BigDecimal target = tank.getMaxCapacity().multiply(tank.getTargetFillPercent())
                .movePointLeft(2).setScale(3, RoundingMode.DOWN);
        BigDecimal pendingVolume = getPendingVolume(tankId);
        BigDecimal required = target.subtract(tank.getCurrentTankLevel()).subtract(pendingVolume);
        log.info("Low fuel in tank {}: level={}, threshold={}, pending={}, required={}",
                tankId, tank.getCurrentTankLevel(), threshold, pendingVolume, required);
        if (required.signum() <= 0) {
            return false;
        }

        FuelType fuelType = tank.getFuelType();
        FuelDelivery delivery = saveDelivery(tank, fuelType, required, fuelType.getCurrentPricePerLiter(),
                SourceStatus.AUTOMATIC, LocalDateTime.now().plus(deliveryDelay));
        log.info("Created automatic delivery {} for tank {}, volume={}", delivery.getId(), tankId, required);
        return true;
    }

    @Transactional
    public FuelDeliveryResponse cancelFuelDelivery(UUID id) {
        return changeStatus(id, FuelDeliveryStatus.CANCELLED);
    }

    @Transactional
    public FuelDeliveryResponse completeFuelDelivery(UUID id) {
        return changeStatus(id, FuelDeliveryStatus.COMPLETED);
    }

    @Transactional
    public FuelDeliveryResponse changeDeliveryStatus(UUID id, FuelDeliveryStatus status) {
        return changeStatus(id, status);
    }

    @Transactional(readOnly = true)
    public FuelDeliveryResponse getDelivery(UUID id) {
        return fuelDeliveryRepository.findById(id)
                .map(this::toResponse)
                .orElseThrow(() -> new NotFoundException("Fuel delivery not found with id: " + id));
    }

    @Transactional(readOnly = true)
    public List<FuelDeliveryResponse> getTankDeliveries(UUID tankId) {
        if (!fuelTankRepository.existsById(tankId)) {
            throw new NotFoundException("Fuel tank not found with id: " + tankId);
        }
        return fuelDeliveryRepository.findAllByFuelTank_IdOrderByCreatedAtDescIdAsc(tankId).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<FuelDeliveryResponse> getDeliveries(
            UUID tankId, UUID fuelTypeId, FuelDeliveryStatus status, SourceStatus source,
            LocalDateTime dateFrom, LocalDateTime dateTo
    ) {
        if (dateFrom != null && dateTo != null && dateFrom.isAfter(dateTo)) {
            throw new InvalidRequestException("INVALID_PERIOD", "dateFrom must be before or equal to dateTo");
        }

        Specification<FuelDelivery> filters = (delivery, query, builder) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (tankId != null) {
                predicates.add(builder.equal(delivery.get("fuelTank").get("id"), tankId));
            }
            if (fuelTypeId != null) {
                predicates.add(builder.equal(delivery.get("fuelType").get("id"), fuelTypeId));
            }
            if (status != null) {
                predicates.add(builder.equal(delivery.get("status"), status));
            }
            if (source != null) {
                predicates.add(builder.equal(delivery.get("source"), source));
            }
            if (dateFrom != null) {
                predicates.add(builder.greaterThanOrEqualTo(delivery.get("createdAt"), dateFrom));
            }
            if (dateTo != null) {
                predicates.add(builder.lessThanOrEqualTo(delivery.get("createdAt"), dateTo));
            }
            return builder.and(predicates.toArray(Predicate[]::new));
        };
        return fuelDeliveryRepository.findAll(filters, Sort.by(Sort.Order.desc("createdAt"), Sort.Order.asc("id")))
                .stream()
                .map(this::toResponse)
                .toList();
    }

    private FuelDeliveryResponse changeStatus(UUID id, FuelDeliveryStatus status) {
        FuelDelivery delivery = fuelDeliveryRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new NotFoundException(
                        "Fuel delivery not found with id: " + id
                ));

        boolean allowed = switch (delivery.getStatus()) {
            case CREATED -> status == FuelDeliveryStatus.IN_TRANSIT || status == FuelDeliveryStatus.CANCELLED;
            case IN_TRANSIT -> status == FuelDeliveryStatus.DELIVERED || status == FuelDeliveryStatus.CANCELLED;
            case DELIVERED -> status == FuelDeliveryStatus.COMPLETED;
            case COMPLETED, CANCELLED -> false;
        };
        if (!allowed) {
            throw new BusinessException("INVALID_OPERATION_STATE",
                    "Delivery cannot move from " + delivery.getStatus() + " to " + status);
        }

        switch (status) {
            case DELIVERED -> delivery.setDeliveredAt(LocalDateTime.now());
            case COMPLETED -> addFuelToTank(delivery);
            case CANCELLED -> lockTank(delivery.getFuelTank().getId());
            default -> { }
        }
        delivery.setStatus(status);
        FuelDelivery savedDelivery = fuelDeliveryRepository.save(delivery);
        if (status == FuelDeliveryStatus.COMPLETED) {
            log.info("Completed delivery {} for tank {}, volume={}",
                    id, delivery.getFuelTank().getId(), delivery.getVolumeLiters());
        }
        return toResponse(savedDelivery);
    }

    private void addFuelToTank(FuelDelivery delivery) {
        FuelTank tank = lockTank(delivery.getFuelTank().getId());

        if (tank.getStatus() != TankStatus.ACTIVE) {
            throw new BusinessException(
                    "TANK_UNAVAILABLE",
                    "Only an active tank can be used"
            );
        }

        BigDecimal sum = delivery.getVolumeLiters().add(tank.getCurrentTankLevel());

        if (sum.compareTo(tank.getMaxCapacity()) > 0) {
            throw new BusinessException(
                    "TANK_OVERFLOW",
                    "Delivery volume exceeds available tank capacity"
            );
        }

        LocalDateTime completedAt = LocalDateTime.now();
        tank.setCurrentTankLevel(sum);
        delivery.setCompletedAt(completedAt);

        FuelMovement fuelMovement = new FuelMovement();
        fuelMovement.setFuelTank(tank);
        fuelMovement.setType(FuelMovementType.DELIVERY);
        fuelMovement.setVolumeLiters(delivery.getVolumeLiters());
        fuelMovement.setCreatedAt(completedAt);
        fuelMovement.setSourceId(delivery.getId());


        fuelMovementRepository.save(fuelMovement);
    }

    private FuelTank lockTank(UUID tankId) {
        return fuelTankRepository.findByIdForUpdate(tankId)
                .orElseThrow(() -> new NotFoundException("Fuel tank not found with id: " + tankId));
    }

    private BigDecimal getPendingVolume(UUID tankId) {
        return fuelDeliveryRepository.sumVolumeByTankIdAndStatuses(tankId, PENDING_STATUSES);
    }

    private FuelDelivery saveDelivery(FuelTank tank, FuelType fuelType, BigDecimal volume, BigDecimal price,
                                      SourceStatus source, LocalDateTime expectedDeliveryAt) {
        FuelDelivery delivery = new FuelDelivery();
        delivery.setFuelTank(tank);
        delivery.setFuelType(fuelType);
        delivery.setVolumeLiters(volume);
        delivery.setPricePerLiter(price);
        delivery.setTotalPrice(volume.multiply(price).setScale(2, RoundingMode.HALF_UP));
        delivery.setStatus(FuelDeliveryStatus.CREATED);
        delivery.setSource(source);
        delivery.setCreatedAt(LocalDateTime.now());
        delivery.setExpectedDeliveryAt(expectedDeliveryAt);
        return fuelDeliveryRepository.save(delivery);
    }

    private FuelDeliveryResponse toResponse(FuelDelivery fuelDelivery) {

        return new FuelDeliveryResponse(
                fuelDelivery.getId(),
                fuelDelivery.getFuelTank().getId(),
                fuelDelivery.getFuelType().getId(),
                fuelDelivery.getPricePerLiter(),
                fuelDelivery.getTotalPrice(),
                fuelDelivery.getSource(),
                fuelDelivery.getExpectedDeliveryAt(),
                fuelDelivery.getVolumeLiters(),
                fuelDelivery.getDeliveredAt(),
                fuelDelivery.getStatus(),
                fuelDelivery.getCreatedAt(),
                fuelDelivery.getCompletedAt()
        );
    }
}
