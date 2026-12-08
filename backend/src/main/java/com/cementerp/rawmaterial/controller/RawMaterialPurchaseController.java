package com.cementerp.rawmaterial.controller;

import com.cementerp.common.pagination.PagedResponse;
import com.cementerp.rawmaterial.dto.RawMaterialStockDtos;
import com.cementerp.rawmaterial.service.RawMaterialPurchaseService;
import jakarta.validation.Valid;
import java.time.LocalDate;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/raw-materials/purchases")
public class RawMaterialPurchaseController {

    private final RawMaterialPurchaseService purchaseService;

    public RawMaterialPurchaseController(RawMaterialPurchaseService purchaseService) {
        this.purchaseService = purchaseService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('RAW_MATERIAL_READ')")
    public PagedResponse<RawMaterialStockDtos.PurchaseSummaryDto> list(
            @RequestHeader(value = "X-Plant-Id", required = false) Long headerPlantId,
            @RequestParam(required = false) Long plantId,
            @RequestParam(required = false) Long supplierId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
            @RequestParam(required = false) String search,
            @PageableDefault(size = 20, sort = "purchaseDate", direction = Sort.Direction.DESC) Pageable pageable) {
        return purchaseService.list(
                plantId != null ? plantId : headerPlantId, supplierId, fromDate, toDate, search, pageable);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('RAW_MATERIAL_READ')")
    public RawMaterialStockDtos.PurchaseDetailDto getById(@PathVariable Long id) {
        return purchaseService.getById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('RAW_MATERIAL_PURCHASE_CREATE')")
    public RawMaterialStockDtos.PurchaseDetailDto create(
            @RequestHeader(value = "X-Plant-Id", required = false) Long headerPlantId,
            @Valid @RequestBody RawMaterialStockDtos.CreatePurchaseRequest request) {
        return purchaseService.recordPurchase(headerPlantId, request);
    }
}
