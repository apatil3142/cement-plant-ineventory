package com.cementerp.rawmaterial.repository;

import com.cementerp.rawmaterial.entity.RawMaterial;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RawMaterialRepository extends JpaRepository<RawMaterial, Long> {

    Optional<RawMaterial> findByCodeIgnoreCase(String code);

    boolean existsByCodeIgnoreCase(String code);

    List<RawMaterial> findAllByActiveTrueOrderByNameAsc();

    @Query("""
            SELECT rm FROM RawMaterial rm
            WHERE (:search IS NULL OR :search = ''
                   OR LOWER(rm.code) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(rm.name) LIKE LOWER(CONCAT('%', :search, '%')))
              AND (:active IS NULL OR rm.active = :active)
            """)
    Page<RawMaterial> search(@Param("search") String search, @Param("active") Boolean active, Pageable pageable);
}
