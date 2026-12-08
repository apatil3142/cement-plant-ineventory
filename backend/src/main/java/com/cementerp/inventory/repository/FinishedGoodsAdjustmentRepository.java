package com.cementerp.inventory.repository;

import com.cementerp.inventory.entity.FinishedGoodsAdjustment;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface FinishedGoodsAdjustmentRepository extends JpaRepository<FinishedGoodsAdjustment, Long> {

    @EntityGraph(attributePaths = {"plant", "product"})
    Optional<FinishedGoodsAdjustment> findWithDetailsById(Long id);

    @EntityGraph(attributePaths = {"product"})
    @Query("SELECT a FROM FinishedGoodsAdjustment a WHERE a.plant.id = :plantId "
            + "AND (:status IS NULL OR a.status = :status)")
    Page<FinishedGoodsAdjustment> searchByPlant(
            @Param("plantId") Long plantId,
            @Param("status") FinishedGoodsAdjustment.Status status,
            Pageable pageable);
}
