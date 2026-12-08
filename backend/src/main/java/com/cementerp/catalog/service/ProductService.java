package com.cementerp.catalog.service;

import com.cementerp.catalog.dto.CatalogDtos;
import com.cementerp.catalog.entity.Product;
import com.cementerp.catalog.entity.ProductBomItem;
import com.cementerp.catalog.entity.ProductCategory;
import com.cementerp.catalog.repository.ProductBomItemRepository;
import com.cementerp.catalog.repository.ProductRepository;
import com.cementerp.common.exception.BusinessRuleException;
import com.cementerp.common.exception.ResourceNotFoundException;
import com.cementerp.common.pagination.PagedResponse;
import com.cementerp.rawmaterial.entity.RawMaterial;
import com.cementerp.rawmaterial.service.RawMaterialService;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProductService {

    private final ProductRepository productRepository;
    private final ProductCategoryService categoryService;
    private final ProductBomItemRepository bomItemRepository;
    private final RawMaterialService rawMaterialService;

    public ProductService(
            ProductRepository productRepository,
            ProductCategoryService categoryService,
            ProductBomItemRepository bomItemRepository,
            RawMaterialService rawMaterialService) {
        this.productRepository = productRepository;
        this.categoryService = categoryService;
        this.bomItemRepository = bomItemRepository;
        this.rawMaterialService = rawMaterialService;
    }

    @Transactional(readOnly = true)
    public PagedResponse<CatalogDtos.ProductDto> list(String search, Long categoryId, Boolean active, Pageable pageable) {
        return PagedResponse.from(productRepository.search(search, categoryId, active, pageable)
                .map(CatalogDtos.ProductDto::from));
    }

    @Transactional(readOnly = true)
    public List<CatalogDtos.ProductDto> listAllActive() {
        return productRepository.findAllByActiveTrueOrderByNameAsc().stream()
                .map(CatalogDtos.ProductDto::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public Product getEntityOrThrow(Long id) {
        return productRepository.findWithCategoryById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product", id));
    }

    @Transactional(readOnly = true)
    public Set<Product> getEntitiesByIdsOrThrow(Collection<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return new HashSet<>();
        }
        List<Product> found = productRepository.findByIdIn(ids);
        if (found.size() != new HashSet<>(ids).size()) {
            throw new BusinessRuleException("INVALID_PRODUCT_IDS", "One or more selected products do not exist");
        }
        return new HashSet<>(found);
    }

    @Transactional
    public CatalogDtos.ProductDto create(CatalogDtos.UpsertProductRequest req) {
        String normalizedSku = req.sku().trim().toUpperCase();
        if (productRepository.existsBySkuIgnoreCase(normalizedSku)) {
            throw new BusinessRuleException(HttpStatus.CONFLICT, "SKU_EXISTS", "Product SKU already exists: " + normalizedSku);
        }

        ProductCategory category = categoryService.getEntityOrThrow(req.categoryId());
        Product product = new Product();
        applyFields(product, category, normalizedSku, req);
        product.setActive(req.active() == null || req.active());
        return CatalogDtos.ProductDto.from(productRepository.save(product));
    }

    @Transactional
    public CatalogDtos.ProductDto update(Long id, CatalogDtos.UpsertProductRequest req) {
        Product product = getEntityOrThrow(id);
        String normalizedSku = req.sku().trim().toUpperCase();
        if (!product.getSku().equalsIgnoreCase(normalizedSku) && productRepository.existsBySkuIgnoreCase(normalizedSku)) {
            throw new BusinessRuleException(HttpStatus.CONFLICT, "SKU_EXISTS", "Product SKU already exists: " + normalizedSku);
        }

        ProductCategory category = categoryService.getEntityOrThrow(req.categoryId());
        applyFields(product, category, normalizedSku, req);
        if (req.active() != null) {
            product.setActive(req.active());
        }
        return CatalogDtos.ProductDto.from(productRepository.save(product));
    }

    @Transactional(readOnly = true)
    public List<CatalogDtos.BomItemDto> getBom(Long productId) {
        getEntityOrThrow(productId);
        return bomItemRepository.findAllByProductIdOrderByIdAsc(productId).stream()
                .map(CatalogDtos.BomItemDto::from)
                .toList();
    }

    @Transactional
    public List<CatalogDtos.BomItemDto> replaceBom(Long productId, CatalogDtos.ReplaceBomRequest req) {
        Product product = getEntityOrThrow(productId);

        Set<Long> seenMaterials = new HashSet<>();
        for (CatalogDtos.BomItemRequest item : req.items()) {
            if (!seenMaterials.add(item.rawMaterialId())) {
                throw new BusinessRuleException("DUPLICATE_BOM_MATERIAL", "Duplicate raw material in BOM recipe");
            }
        }

        bomItemRepository.deleteAllByProductId(productId);
        bomItemRepository.flush();

        for (CatalogDtos.BomItemRequest itemReq : req.items()) {
            RawMaterial rm = rawMaterialService.getEntityOrThrow(itemReq.rawMaterialId());
            ProductBomItem bomItem = new ProductBomItem();
            bomItem.setProduct(product);
            bomItem.setRawMaterial(rm);
            bomItem.setQtyPerUnit(itemReq.qtyPerUnit());
            bomItem.setNotes(itemReq.notes() != null && !itemReq.notes().isBlank() ? itemReq.notes().trim() : null);
            bomItemRepository.save(bomItem);
        }

        return bomItemRepository.findAllByProductIdOrderByIdAsc(productId).stream()
                .map(CatalogDtos.BomItemDto::from)
                .toList();
    }

    private void applyFields(Product product, ProductCategory category, String normalizedSku, CatalogDtos.UpsertProductRequest req) {
        product.setCategory(category);
        product.setSku(normalizedSku);
        product.setName(req.name().trim());
        product.setDimensions(req.dimensions() != null && !req.dimensions().isBlank() ? req.dimensions().trim() : null);
        product.setWeightKg(req.weightKg());
        product.setUnit(req.unit().trim().toUpperCase());
        product.setSellingPrice(req.sellingPrice());
        product.setCuringDays(req.curingDays() != null ? req.curingDays() : 0);
        product.setHsnCode(req.hsnCode() != null && !req.hsnCode().isBlank() ? req.hsnCode().trim() : null);
    }
}
