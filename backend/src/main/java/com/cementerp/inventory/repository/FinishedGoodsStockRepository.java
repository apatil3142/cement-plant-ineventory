package com.cementerp.inventory.repository;

import com.cementerp.inventory.entity.FinishedGoodsStock;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface FinishedGoodsStockRepository extends JpaRepository<FinishedGoodsStock, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM FinishedGoodsStock s WHERE s.plant.id = :plantId AND s.product.id = :productId")
    Optional<FinishedGoodsStock> findForUpdate(@Param("plantId") Long plantId, @Param("productId") Long productId);

    @EntityGraph(attributePaths = {"product", "product.category"})
    List<FinishedGoodsStock> findAllByPlantId(Long plantId);
}
