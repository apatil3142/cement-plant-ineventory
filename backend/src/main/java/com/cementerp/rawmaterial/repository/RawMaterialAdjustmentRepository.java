package com.cementerp.rawmaterial.repository;

import com.cementerp.rawmaterial.entity.RawMaterialAdjustment;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RawMaterialAdjustmentRepository extends JpaRepository<RawMaterialAdjustment, Long> {

    @EntityGraph(attributePaths = {"plant", "rawMaterial"})
    Optional<RawMaterialAdjustment> findWithDetailsById(Long id);

    @EntityGraph(attributePaths = {"rawMaterial"})
    @Query("SELECT a FROM RawMaterialAdjustment a WHERE a.plant.id = :plantId "
            + "AND (:status IS NULL OR a.status = :status)")
    Page<RawMaterialAdjustment> searchByPlant(
            @Param("plantId") Long plantId,
            @Param("status") RawMaterialAdjustment.Status status,
            Pageable pageable);
}
