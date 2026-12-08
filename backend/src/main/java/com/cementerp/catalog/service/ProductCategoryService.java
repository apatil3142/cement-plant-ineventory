package com.cementerp.catalog.service;

import com.cementerp.catalog.dto.CatalogDtos;
import com.cementerp.catalog.entity.ProductCategory;
import com.cementerp.catalog.repository.ProductCategoryRepository;
import com.cementerp.common.exception.BusinessRuleException;
import com.cementerp.common.exception.ResourceNotFoundException;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProductCategoryService {

    private final ProductCategoryRepository categoryRepository;

    public ProductCategoryService(ProductCategoryRepository categoryRepository) {
        this.categoryRepository = categoryRepository;
    }

    @Transactional(readOnly = true)
    public List<CatalogDtos.ProductCategoryDto> listAll(boolean activeOnly) {
        List<ProductCategory> categories = activeOnly
                ? categoryRepository.findAllByActiveTrueOrderByNameAsc()
                : categoryRepository.findAllByOrderByNameAsc();
        return categories.stream().map(CatalogDtos.ProductCategoryDto::from).toList();
    }

    @Transactional(readOnly = true)
    public ProductCategory getEntityOrThrow(Long id) {
        return categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("ProductCategory", id));
    }

    @Transactional
    public CatalogDtos.ProductCategoryDto create(CatalogDtos.UpsertCategoryRequest req) {
        String name = req.name().trim();
        if (categoryRepository.existsByNameIgnoreCase(name)) {
            throw new BusinessRuleException(HttpStatus.CONFLICT, "CATEGORY_EXISTS", "Category already exists: " + name);
        }
        ProductCategory category = new ProductCategory();
        category.setName(name);
        category.setDescription(req.description() != null && !req.description().isBlank() ? req.description().trim() : null);
        category.setActive(req.active() == null || req.active());
        return CatalogDtos.ProductCategoryDto.from(categoryRepository.save(category));
    }

    @Transactional
    public CatalogDtos.ProductCategoryDto update(Long id, CatalogDtos.UpsertCategoryRequest req) {
        ProductCategory category = getEntityOrThrow(id);
        String name = req.name().trim();
        if (!category.getName().equalsIgnoreCase(name) && categoryRepository.existsByNameIgnoreCase(name)) {
            throw new BusinessRuleException(HttpStatus.CONFLICT, "CATEGORY_EXISTS", "Category already exists: " + name);
        }
        category.setName(name);
        category.setDescription(req.description() != null && !req.description().isBlank() ? req.description().trim() : null);
        if (req.active() != null) {
            category.setActive(req.active());
        }
        return CatalogDtos.ProductCategoryDto.from(categoryRepository.save(category));
    }
}
