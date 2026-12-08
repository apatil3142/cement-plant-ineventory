package com.cementerp.common.plant;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record PlantDto(Long id, String code, String name, String location, boolean active) {

    public static PlantDto from(Plant plant) {
        return new PlantDto(plant.getId(), plant.getCode(), plant.getName(), plant.getLocation(), plant.isActive());
    }

    public record CreatePlantRequest(
            @NotBlank @Size(max = 32) String code,
            @NotBlank @Size(max = 120) String name,
            @Size(max = 255) String location) {
    }
}
