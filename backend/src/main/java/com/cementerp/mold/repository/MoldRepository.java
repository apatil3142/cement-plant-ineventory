package com.cementerp.mold.repository;

import com.cementerp.mold.entity.Mold;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MoldRepository extends JpaRepository<Mold, Long> {

    boolean existsByMoldCodeIgnoreCase(String moldCode);

    @EntityGraph(attributePaths = {"plant", "compatibleProducts"})
    Optional<Mold> findWithDetailsById(Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT m FROM Mold m WHERE m.id = :id")
    Optional<Mold> findForUpdate(@Param("id") Long id);

    @EntityGraph(attributePaths = {"plant", "compatibleProducts"})
    List<Mold> findAllByPlantIdAndActiveTrueOrderByMoldCodeAsc(Long plantId);

    @EntityGraph(attributePaths = {"plant", "compatibleProducts"})
    @Query("SELECT m FROM Mold m WHERE m.plant.id = :plantId "
            + "AND (:search IS NULL OR :search = '' "
            + "OR LOWER(m.moldCode) LIKE LOWER(CONCAT('%', :search, '%')) "
            + "OR LOWER(m.name) LIKE LOWER(CONCAT('%', :search, '%'))) "
            + "AND (:status IS NULL OR m.status = :status) "
            + "AND (:active IS NULL OR m.active = :active)")
    Page<Mold> searchByPlant(
            @Param("plantId") Long plantId,
            @Param("search") String search,
            @Param("status") Mold.Status status,
            @Param("active") Boolean active,
            Pageable pageable);
}
