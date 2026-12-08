package com.cementerp.production.repository;

import com.cementerp.production.entity.ProductionOrder;
import java.time.LocalDate;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProductionOrderRepository extends JpaRepository<ProductionOrder, Long> {

    @EntityGraph(attributePaths = {"plant", "product", "product.category", "mold"})
    Optional<ProductionOrder> findWithDetailsById(Long id);

    @EntityGraph(attributePaths = {"product", "mold"})
    @Query("SELECT o FROM ProductionOrder o WHERE o.plant.id = :plantId "
            + "AND (:status IS NULL OR o.status = :status) "
            + "AND (:search IS NULL OR :search = '' "
            + "OR LOWER(o.orderNo) LIKE LOWER(CONCAT('%', :search, '%')) "
            + "OR LOWER(o.product.name) LIKE LOWER(CONCAT('%', :search, '%')) "
            + "OR LOWER(o.product.sku) LIKE LOWER(CONCAT('%', :search, '%')))")
    Page<ProductionOrder> searchByPlant(
            @Param("plantId") Long plantId,
            @Param("status") ProductionOrder.Status status,
            @Param("search") String search,
            Pageable pageable);

    boolean existsByMoldIdAndProductionDateAndShiftAndStatusNot(
            Long moldId, LocalDate productionDate, ProductionOrder.Shift shift, ProductionOrder.Status excludedStatus);

    long countByProductionDate(LocalDate productionDate);
}
