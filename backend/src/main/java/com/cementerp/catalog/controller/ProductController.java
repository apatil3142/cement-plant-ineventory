package com.cementerp.catalog.controller;

import com.cementerp.catalog.dto.CatalogDtos;
import com.cementerp.catalog.service.ProductService;
import com.cementerp.common.pagination.PagedResponse;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/products")
public class ProductController {

    private final ProductService productService;

    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('PRODUCT_READ')")
    public PagedResponse<CatalogDtos.ProductDto> list(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) Boolean active,
            @PageableDefault(size = 20, sort = "name", direction = Sort.Direction.ASC) Pageable pageable) {
        return productService.list(search, categoryId, active, pageable);
    }

    @GetMapping("/active")
    @PreAuthorize("hasAuthority('PRODUCT_READ')")
    public List<CatalogDtos.ProductDto> listAllActive() {
        return productService.listAllActive();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('PRODUCT_WRITE')")
    public CatalogDtos.ProductDto create(@Valid @RequestBody CatalogDtos.UpsertProductRequest request) {
        return productService.create(request);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('PRODUCT_WRITE')")
    public CatalogDtos.ProductDto update(
            @PathVariable Long id,
            @Valid @RequestBody CatalogDtos.UpsertProductRequest request) {
        return productService.update(id, request);
    }

    @GetMapping("/{id}/bom")
    @PreAuthorize("hasAuthority('PRODUCT_READ')")
    public List<CatalogDtos.BomItemDto> getBom(@PathVariable Long id) {
        return productService.getBom(id);
    }

    @PutMapping("/{id}/bom")
    @PreAuthorize("hasAuthority('PRODUCT_WRITE')")
    public List<CatalogDtos.BomItemDto> replaceBom(
            @PathVariable Long id,
            @Valid @RequestBody CatalogDtos.ReplaceBomRequest request) {
        return productService.replaceBom(id, request);
    }
}
