package com.cementerp.common.plant;

import com.cementerp.common.exception.BusinessRuleException;
import com.cementerp.common.exception.ResourceNotFoundException;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PlantService {

    private final PlantRepository plantRepository;

    public PlantService(PlantRepository plantRepository) {
        this.plantRepository = plantRepository;
    }

    @Transactional(readOnly = true)
    public List<PlantDto> listActivePlants() {
        return plantRepository.findAllByActiveTrueOrderByIdAsc().stream()
                .map(PlantDto::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public Plant getActivePlantOrThrow(Long plantId) {
        Plant plant = plantRepository.findById(plantId)
                .orElseThrow(() -> new ResourceNotFoundException("Plant", plantId));
        if (!plant.isActive()) {
            throw new BusinessRuleException("PLANT_INACTIVE", "Plant is inactive: " + plant.getCode());
        }
        return plant;
    }

    @Transactional(readOnly = true)
    public Plant getDefaultPlantOrThrow() {
        return plantRepository.findByCode("PLANT-01")
                .or(() -> plantRepository.findAllByActiveTrueOrderByIdAsc().stream().findFirst())
                .orElseThrow(() -> new ResourceNotFoundException("No active plant configured"));
    }

    @Transactional
    public PlantDto createPlant(PlantDto.CreatePlantRequest request) {
        String normalizedCode = request.code().trim().toUpperCase();
        if (plantRepository.findByCode(normalizedCode).isPresent()) {
            throw new BusinessRuleException(HttpStatus.CONFLICT, "PLANT_CODE_EXISTS", "Plant code already exists: " + normalizedCode);
        }
        Plant plant = new Plant();
        plant.setCode(normalizedCode);
        plant.setName(request.name().trim());
        plant.setLocation(request.location() != null ? request.location().trim() : null);
        plant.setActive(true);
        return PlantDto.from(plantRepository.save(plant));
    }
}
