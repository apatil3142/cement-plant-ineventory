package com.cementerp.rawmaterial.repository;

import com.cementerp.rawmaterial.entity.RawMaterialPurchase;
import java.time.LocalDate;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RawMaterialPurchaseRepository extends JpaRepository<RawMaterialPurchase, Long> {

    @EntityGraph(attributePaths = {"plant", "supplier", "items", "items.rawMaterial"})
    Optional<RawMaterialPurchase> findWithDetailsById(Long id);

    @EntityGraph(attributePaths = {"plant", "supplier"})
    @Query("SELECT p FROM RawMaterialPurchase p WHERE p.plant.id = :plantId "
            + "AND (:supplierId IS NULL OR p.supplier.id = :supplierId) "
            + "AND (:fromDate IS NULL OR p.purchaseDate >= :fromDate) "
            + "AND (:toDate IS NULL OR p.purchaseDate <= :toDate) "
            + "AND (:search IS NULL OR :search = '' "
            + "OR LOWER(p.purchaseNo) LIKE LOWER(CONCAT('%', :search, '%')) "
            + "OR LOWER(COALESCE(p.invoiceNo, '')) LIKE LOWER(CONCAT('%', :search, '%')) "
            + "OR LOWER(p.supplier.name) LIKE LOWER(CONCAT('%', :search, '%')))")
    Page<RawMaterialPurchase> searchByPlant(
            @Param("plantId") Long plantId,
            @Param("supplierId") Long supplierId,
            @Param("fromDate") LocalDate fromDate,
            @Param("toDate") LocalDate toDate,
            @Param("search") String search,
            Pageable pageable);

    long countByPurchaseDate(LocalDate purchaseDate);
}
