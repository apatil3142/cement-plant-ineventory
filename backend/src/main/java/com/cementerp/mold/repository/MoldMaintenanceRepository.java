package com.cementerp.mold.repository;

import com.cementerp.mold.entity.MoldMaintenance;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MoldMaintenanceRepository extends JpaRepository<MoldMaintenance, Long> {
    List<MoldMaintenance> findTop50ByMoldIdOrderByServiceDateDescIdDesc(Long moldId);
}
