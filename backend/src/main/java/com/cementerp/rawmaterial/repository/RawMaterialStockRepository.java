package com.cementerp.rawmaterial.repository;

import com.cementerp.rawmaterial.entity.RawMaterialStock;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RawMaterialStockRepository extends JpaRepository<RawMaterialStock, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM RawMaterialStock s WHERE s.plant.id = :plantId AND s.rawMaterial.id = :rawMaterialId")
    Optional<RawMaterialStock> findForUpdate(@Param("plantId") Long plantId, @Param("rawMaterialId") Long rawMaterialId);

    @EntityGraph(attributePaths = {"rawMaterial"})
    List<RawMaterialStock> findAllByPlantId(Long plantId);
}
