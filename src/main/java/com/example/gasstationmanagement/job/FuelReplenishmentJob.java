package com.example.gasstationmanagement.job;

import com.example.gasstationmanagement.enums.TankStatus;
import com.example.gasstationmanagement.repository.FuelTankRepository;
import com.example.gasstationmanagement.service.FuelDeliveryService;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.UUID;

@Component
@ConditionalOnProperty(name = "gas-station.replenishment.enabled", havingValue = "true", matchIfMissing = true)
public class FuelReplenishmentJob {
    private static final Logger log = LoggerFactory.getLogger(FuelReplenishmentJob.class);

    private final FuelTankRepository fuelTankRepository;
    private final FuelDeliveryService fuelDeliveryService;
    private final Duration deliveryDelay;

    public FuelReplenishmentJob(
            FuelTankRepository fuelTankRepository,
            FuelDeliveryService fuelDeliveryService,
            @Value("${gas-station.replenishment.delivery-delay}") Duration deliveryDelay
    ) {
        this.fuelTankRepository = fuelTankRepository;
        this.fuelDeliveryService = fuelDeliveryService;
        this.deliveryDelay = deliveryDelay;
    }

    @Scheduled(fixedDelayString = "${gas-station.replenishment.interval}")
    @SchedulerLock(name = "FuelReplenishmentJob",
            lockAtMostFor = "${gas-station.replenishment.lock-at-most-for}",
            lockAtLeastFor = "${gas-station.replenishment.lock-at-least-for}")
    public void replenish() {
        log.info("FuelReplenishmentJob started");
        int created = 0;
        try {
            for (UUID tankId : fuelTankRepository.findReplenishmentCandidates(TankStatus.ACTIVE)) {
                try {
                    if (fuelDeliveryService.replenishTank(tankId, deliveryDelay)) {
                        created++;
                    }
                } catch (RuntimeException exception) {
                    log.error("Failed to check tank {}", tankId, exception);
                }
            }
        } finally {
            log.info("FuelReplenishmentJob finished, created={}", created);
        }
    }
}
