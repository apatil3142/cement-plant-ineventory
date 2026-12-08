package com.cementerp.inventory.repository;

import com.cementerp.inventory.entity.InventoryTransaction;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface InventoryTransactionRepository extends JpaRepository<InventoryTransaction, Long> {

    @EntityGraph(attributePaths = {"product"})
    @Query("SELECT t FROM InventoryTransaction t WHERE t.plant.id = :plantId "
            + "AND (:productId IS NULL OR t.product.id = :productId) "
            + "AND (:txnType IS NULL OR t.txnType = :txnType)")
    Page<InventoryTransaction> searchLedger(
            @Param("plantId") Long plantId,
            @Param("productId") Long productId,
            @Param("txnType") InventoryTransaction.TxnType txnType,
            Pageable pageable);
}
