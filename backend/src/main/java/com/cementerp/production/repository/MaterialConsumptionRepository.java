package com.cementerp.production.repository;

import com.cementerp.production.entity.MaterialConsumption;
import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MaterialConsumptionRepository extends JpaRepository<MaterialConsumption, Long> {

    @EntityGraph(attributePaths = {"rawMaterial"})
    List<MaterialConsumption> findAllByProductionBatchIdOrderByIdAsc(Long productionBatchId);
}
