package com.cementerp.mold.repository;

import com.cementerp.mold.entity.MoldUsage;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MoldUsageRepository extends JpaRepository<MoldUsage, Long> {
    List<MoldUsage> findTop50ByMoldIdOrderByCreatedAtDesc(Long moldId);
}
