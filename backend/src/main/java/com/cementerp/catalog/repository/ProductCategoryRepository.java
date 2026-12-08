package com.cementerp.catalog.repository;

import com.cementerp.catalog.entity.ProductCategory;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProductCategoryRepository extends JpaRepository<ProductCategory, Long> {
    boolean existsByNameIgnoreCase(String name);
    List<ProductCategory> findAllByOrderByNameAsc();
    List<ProductCategory> findAllByActiveTrueOrderByNameAsc();
}
