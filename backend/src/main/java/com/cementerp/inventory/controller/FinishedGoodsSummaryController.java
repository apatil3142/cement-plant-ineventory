package com.cementerp.inventory.controller;

import com.cementerp.common.pagination.PagedResponse;
import com.cementerp.inventory.dto.InventoryDtos;
import com.cementerp.inventory.entity.FinishedGoodsAdjustment;
import com.cementerp.inventory.entity.InventoryTransaction;
import com.cementerp.inventory.service.FinishedGoodsAdjustmentService;
import com.cementerp.inventory.service.FinishedGoodsStockService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/inventory/finished-goods")
public class FinishedGoodsSummaryController {

    private final FinishedGoodsStockService stockService;
    private final FinishedGoodsAdjustmentService adjustmentService;

    public FinishedGoodsSummaryController(
            FinishedGoodsStockService stockService,
            FinishedGoodsAdjustmentService adjustmentService) {
        this.stockService = stockService;
        this.adjustmentService = adjustmentService;
    }

    @GetMapping("/summary")
    @PreAuthorize("hasAuthority('INVENTORY_READ') or hasAuthority('DASHBOARD_VIEW')")
    public FinishedGoodsStockService.PlantStockTotals getSummary(
            @RequestHeader(value = "X-Plant-Id", required = false) Long headerPlantId,
            @RequestParam(required = false) Long plantId) {
        return stockService.getPlantTotals(plantId != null ? plantId : headerPlantId);
    }

    @GetMapping
    @PreAuthorize("hasAuthority('INVENTORY_READ') or hasAuthority('SALES_READ')")
    public InventoryDtos.FgStockOverviewDto getStockOverview(
            @RequestHeader(value = "X-Plant-Id", required = false) Long headerPlantId,
            @RequestParam(required = false) Long plantId,
            @RequestParam(required = false) Long categoryId) {
        return stockService.getStockOverview(plantId != null ? plantId : headerPlantId, categoryId);
    }

    @PostMapping("/curing-release")
    @PreAuthorize("hasAuthority('INVENTORY_CURING_RELEASE')")
    public InventoryDtos.FgStockItemDto releaseCuring(
            @RequestHeader(value = "X-Plant-Id", required = false) Long headerPlantId,
            @Valid @RequestBody InventoryDtos.CuringReleaseRequest request) {
        return stockService.releaseFromCuring(headerPlantId, request);
    }

    @GetMapping("/ledger")
    @PreAuthorize("hasAuthority('INVENTORY_READ')")
    public PagedResponse<InventoryDtos.FgLedgerEntryDto> getLedger(
            @RequestHeader(value = "X-Plant-Id", required = false) Long headerPlantId,
            @RequestParam(required = false) Long plantId,
            @RequestParam(required = false) Long productId,
            @RequestParam(required = false) InventoryTransaction.TxnType txnType,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return stockService.getLedger(plantId != null ? plantId : headerPlantId, productId, txnType, pageable);
    }

    @GetMapping("/adjustments")
    @PreAuthorize("hasAuthority('INVENTORY_READ')")
    public PagedResponse<InventoryDtos.FgAdjustmentDto> listAdjustments(
            @RequestHeader(value = "X-Plant-Id", required = false) Long headerPlantId,
            @RequestParam(required = false) Long plantId,
            @RequestParam(required = false) FinishedGoodsAdjustment.Status status,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return adjustmentService.list(plantId != null ? plantId : headerPlantId, status, pageable);
    }

    @PostMapping("/adjustments")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('INVENTORY_CURING_RELEASE') or hasAuthority('INVENTORY_ADJUST_APPROVE')")
    public InventoryDtos.FgAdjustmentDto createAdjustment(
            @RequestHeader(value = "X-Plant-Id", required = false) Long headerPlantId,
            @Valid @RequestBody InventoryDtos.CreateFgAdjustmentRequest request) {
        return adjustmentService.createRequest(headerPlantId, request);
    }

    @PostMapping("/adjustments/{id}/approve")
    @PreAuthorize("hasAuthority('INVENTORY_ADJUST_APPROVE')")
    public InventoryDtos.FgAdjustmentDto approveAdjustment(@PathVariable Long id, Authentication authentication) {
        return adjustmentService.approve(id, authentication.getName());
    }

    @PostMapping("/adjustments/{id}/reject")
    @PreAuthorize("hasAuthority('INVENTORY_ADJUST_APPROVE')")
    public InventoryDtos.FgAdjustmentDto rejectAdjustment(
            @PathVariable Long id,
            @Valid @RequestBody InventoryDtos.RejectFgAdjustmentRequest request,
            Authentication authentication) {
        return adjustmentService.reject(id, authentication.getName(), request.rejectionReason());
    }
}
