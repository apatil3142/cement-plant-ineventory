package com.cementerp.rawmaterial.controller;

import com.cementerp.common.pagination.PagedResponse;
import com.cementerp.rawmaterial.dto.RawMaterialDtos;
import com.cementerp.rawmaterial.service.SupplierService;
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
@RequestMapping("/api/v1/suppliers")
public class SupplierController {

    private final SupplierService supplierService;

    public SupplierController(SupplierService supplierService) {
        this.supplierService = supplierService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('RAW_MATERIAL_READ')")
    public PagedResponse<RawMaterialDtos.SupplierDto> list(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Boolean active,
            @PageableDefault(size = 20, sort = "name", direction = Sort.Direction.ASC) Pageable pageable) {
        return supplierService.list(search, active, pageable);
    }

    @GetMapping("/active")
    @PreAuthorize("hasAuthority('RAW_MATERIAL_READ')")
    public List<RawMaterialDtos.SupplierDto> listAllActive() {
        return supplierService.listAllActive();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('RAW_MATERIAL_WRITE')")
    public RawMaterialDtos.SupplierDto create(@Valid @RequestBody RawMaterialDtos.UpsertSupplierRequest request) {
        return supplierService.create(request);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('RAW_MATERIAL_WRITE')")
    public RawMaterialDtos.SupplierDto update(
            @PathVariable Long id,
            @Valid @RequestBody RawMaterialDtos.UpsertSupplierRequest request) {
        return supplierService.update(id, request);
    }
}
