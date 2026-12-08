package com.cementerp.common.plant;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PlantRepository extends JpaRepository<Plant, Long> {
    Optional<Plant> findByCode(String code);
    List<Plant> findAllByActiveTrueOrderByIdAsc();
}
