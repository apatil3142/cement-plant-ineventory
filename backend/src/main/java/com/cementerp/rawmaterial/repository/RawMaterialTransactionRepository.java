package com.cementerp.rawmaterial.repository;

import com.cementerp.rawmaterial.entity.RawMaterialTransaction;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RawMaterialTransactionRepository extends JpaRepository<RawMaterialTransaction, Long> {

    @EntityGraph(attributePaths = {"rawMaterial"})
    @Query("SELECT t FROM RawMaterialTransaction t WHERE t.plant.id = :plantId "
            + "AND (:rawMaterialId IS NULL OR t.rawMaterial.id = :rawMaterialId) "
            + "AND (:txnType IS NULL OR t.txnType = :txnType)")
    Page<RawMaterialTransaction> searchLedger(
            @Param("plantId") Long plantId,
            @Param("rawMaterialId") Long rawMaterialId,
            @Param("txnType") RawMaterialTransaction.TxnType txnType,
            Pageable pageable);
}
