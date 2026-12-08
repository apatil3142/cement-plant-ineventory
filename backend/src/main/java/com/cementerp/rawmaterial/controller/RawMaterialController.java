package com.cementerp.rawmaterial.controller;

import com.cementerp.common.pagination.PagedResponse;
import com.cementerp.rawmaterial.dto.RawMaterialDtos;
import com.cementerp.rawmaterial.service.RawMaterialService;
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
@RequestMapping("/api/v1/raw-materials")
public class RawMaterialController {

    private final RawMaterialService rawMaterialService;

    public RawMaterialController(RawMaterialService rawMaterialService) {
        this.rawMaterialService = rawMaterialService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('RAW_MATERIAL_READ')")
    public PagedResponse<RawMaterialDtos.RawMaterialDto> list(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Boolean active,
            @PageableDefault(size = 20, sort = "name", direction = Sort.Direction.ASC) Pageable pageable) {
        return rawMaterialService.list(search, active, pageable);
    }

    @GetMapping("/active")
    @PreAuthorize("hasAuthority('RAW_MATERIAL_READ') or hasAuthority('PRODUCT_READ')")
    public List<RawMaterialDtos.RawMaterialDto> listAllActive() {
        return rawMaterialService.listAllActive();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('RAW_MATERIAL_WRITE')")
    public RawMaterialDtos.RawMaterialDto create(@Valid @RequestBody RawMaterialDtos.UpsertRawMaterialRequest request) {
        return rawMaterialService.create(request);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('RAW_MATERIAL_WRITE')")
    public RawMaterialDtos.RawMaterialDto update(
            @PathVariable Long id,
            @Valid @RequestBody RawMaterialDtos.UpsertRawMaterialRequest request) {
        return rawMaterialService.update(id, request);
    }
}
