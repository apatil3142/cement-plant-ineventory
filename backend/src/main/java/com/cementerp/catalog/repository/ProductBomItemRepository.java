package com.cementerp.catalog.repository;

import com.cementerp.catalog.entity.ProductBomItem;
import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProductBomItemRepository extends JpaRepository<ProductBomItem, Long> {

    @EntityGraph(attributePaths = {"rawMaterial"})
    List<ProductBomItem> findAllByProductIdOrderByIdAsc(Long productId);

    void deleteAllByProductId(Long productId);
}
