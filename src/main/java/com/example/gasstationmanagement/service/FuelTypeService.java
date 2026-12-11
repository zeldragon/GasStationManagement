package com.example.gasstationmanagement.service;

import com.example.gasstationmanagement.dto.request.ChangeFuelPriceRequest;
import com.example.gasstationmanagement.dto.request.CreateFuelTypeRequest;
import com.example.gasstationmanagement.dto.response.FuelTypeResponse;
import com.example.gasstationmanagement.enums.FuelTypeStatus;
import com.example.gasstationmanagement.exception.BusinessException;
import com.example.gasstationmanagement.exception.NotFoundException;
import com.example.gasstationmanagement.model.FuelType;
import com.example.gasstationmanagement.repository.FuelTypeRepository;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class FuelTypeService {
    private final FuelTypeRepository fuelTypeRepository;

    public FuelTypeService(FuelTypeRepository fuelTypeRepository){
        this.fuelTypeRepository = fuelTypeRepository;
    }

    private FuelTypeResponse toResponse(FuelType fuelType){

        return new FuelTypeResponse(
                fuelType.getId(),
                fuelType.getCode(),
                fuelType.getName(),
                fuelType.getCurrentPricePerLiter(),
                fuelType.getStatus()
        );
    }

    @Transactional
    public FuelTypeResponse createFuelType(CreateFuelTypeRequest request){

        if (fuelTypeRepository.existsByCode(request.getCode())) {
            throw new BusinessException(
                    "FUEL_TYPE_CODE_ALREADY_EXISTS",
                    "Fuel code already exists"
            );
        }

        FuelType fuelType = new FuelType();

        fuelType.setCode(request.getCode());
        fuelType.setName(request.getName());
        fuelType.setCurrentPricePerLiter(request.getCurrentPricePerLiter());
        fuelType.setStatus(FuelTypeStatus.ACTIVE);

        return toResponse(fuelTypeRepository.save(fuelType));
    }

    @Transactional
    public FuelTypeResponse changePrice(UUID id, ChangeFuelPriceRequest request){

        FuelType fuelType = fuelTypeRepository.findById(id)
                .orElseThrow(() -> new NotFoundException(
                        "Fuel type not found with id: " + id
                ));

        fuelType.setCurrentPricePerLiter(request.getCurrentPricePerLiter());

        fuelTypeRepository.save(fuelType);

        return toResponse(fuelType);
    }

}
