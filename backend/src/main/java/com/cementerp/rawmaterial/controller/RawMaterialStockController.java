package com.cementerp.rawmaterial.controller;

import com.cementerp.common.pagination.PagedResponse;
import com.cementerp.rawmaterial.dto.RawMaterialStockDtos;
import com.cementerp.rawmaterial.entity.RawMaterialTransaction;
import com.cementerp.rawmaterial.service.RawMaterialStockService;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/raw-materials/stock")
public class RawMaterialStockController {

    private final RawMaterialStockService stockService;

    public RawMaterialStockController(RawMaterialStockService stockService) {
        this.stockService = stockService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('RAW_MATERIAL_READ') or hasAuthority('DASHBOARD_VIEW')")
    public RawMaterialStockDtos.StockOverviewDto getStockOverview(
            @RequestHeader(value = "X-Plant-Id", required = false) Long headerPlantId,
            @RequestParam(required = false) Long plantId,
            @RequestParam(defaultValue = "false") boolean alertsOnly) {
        return stockService.getStockOverview(plantId != null ? plantId : headerPlantId, alertsOnly);
    }

    @GetMapping("/ledger")
    @PreAuthorize("hasAuthority('RAW_MATERIAL_READ')")
    public PagedResponse<RawMaterialStockDtos.LedgerEntryDto> getLedger(
            @RequestHeader(value = "X-Plant-Id", required = false) Long headerPlantId,
            @RequestParam(required = false) Long plantId,
            @RequestParam(required = false) Long rawMaterialId,
            @RequestParam(required = false) RawMaterialTransaction.TxnType txnType,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return stockService.getLedger(plantId != null ? plantId : headerPlantId, rawMaterialId, txnType, pageable);
    }
}
