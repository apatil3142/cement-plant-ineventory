package com.cementerp.production.repository;

import com.cementerp.production.entity.ProductionBatch;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProductionBatchRepository extends JpaRepository<ProductionBatch, Long> {

    Optional<ProductionBatch> findFirstByProductionOrderIdOrderByIdAsc(Long productionOrderId);

    List<ProductionBatch> findAllByProductionOrderIdIn(List<Long> orderIds);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @EntityGraph(attributePaths = {"productionOrder", "productionOrder.plant", "productionOrder.product", "productionOrder.mold"})
    @Query("SELECT b FROM ProductionBatch b WHERE b.productionOrder.id = :orderId")
    Optional<ProductionBatch> findForUpdateByOrderId(@Param("orderId") Long orderId);
}
