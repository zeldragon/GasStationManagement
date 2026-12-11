package com.example.gasstationmanagement.service;

import com.example.gasstationmanagement.dto.request.CreateFuelPumpRequest;
import com.example.gasstationmanagement.dto.response.FuelPumpResponse;
import com.example.gasstationmanagement.dto.response.FuelTypeInfoResponse;
import com.example.gasstationmanagement.enums.PumpStatus;
import com.example.gasstationmanagement.exception.BusinessException;
import com.example.gasstationmanagement.exception.NotFoundException;
import com.example.gasstationmanagement.model.FuelPump;
import com.example.gasstationmanagement.model.FuelType;
import com.example.gasstationmanagement.repository.FuelPumpRepository;
import com.example.gasstationmanagement.repository.FuelTypeRepository;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class FuelPumpService {
    private final FuelPumpRepository fuelPumpRepository;
    private final FuelTypeRepository fuelTypeRepository;

    public FuelPumpService(
            FuelPumpRepository fuelPumpRepository,
            FuelTypeRepository fuelTypeRepository
    ) {
        this.fuelPumpRepository = fuelPumpRepository;
        this.fuelTypeRepository = fuelTypeRepository;
    }

    private FuelPumpResponse toResponse(FuelPump fuelPump){
        FuelType fuelType = fuelPump.getFuelType();

        FuelTypeInfoResponse fuelTypeResponse = new FuelTypeInfoResponse(
                fuelType.getId(),
                fuelType.getCode(),
                fuelType.getName()
        );

        return new FuelPumpResponse(
                fuelPump.getId(),
                fuelPump.getPumpNumber(),
                fuelTypeResponse,
                fuelPump.getStatus()
        );
    }

    @Transactional
    public FuelPumpResponse createFuelPump(CreateFuelPumpRequest request){

        if (fuelPumpRepository.existsByPumpNumber(request.getPumpNumber())) {
            throw new BusinessException(
                    "PUMP_NUMBER_ALREADY_EXISTS",
                    "Pump number already exists");
        }

        FuelType fuelType = fuelTypeRepository.findById(request.getFuelTypeId())
                .orElseThrow(() -> new NotFoundException(
                        "Fuel type not found with id: " + request.getFuelTypeId()
                ));

        FuelPump fuelPump = new FuelPump();
        fuelPump.setFuelType(fuelType);
        fuelPump.setPumpNumber(request.getPumpNumber());
        fuelPump.setStatus(PumpStatus.AVAILABLE);

        return toResponse(fuelPumpRepository.save(fuelPump));
    }

    @Transactional
    public List<FuelPumpResponse> getAllFuelPumps() {
        return fuelPumpRepository.findAll()
                .stream()
                .map(fuelPump -> toResponse(fuelPump))
                .toList();
    }
}
