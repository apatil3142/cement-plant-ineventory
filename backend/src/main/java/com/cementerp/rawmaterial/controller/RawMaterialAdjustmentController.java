package com.cementerp.rawmaterial.controller;

import com.cementerp.common.pagination.PagedResponse;
import com.cementerp.rawmaterial.dto.RawMaterialStockDtos;
import com.cementerp.rawmaterial.entity.RawMaterialAdjustment;
import com.cementerp.rawmaterial.service.RawMaterialAdjustmentService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/raw-materials/adjustments")
public class RawMaterialAdjustmentController {

    private final RawMaterialAdjustmentService adjustmentService;

    public RawMaterialAdjustmentController(RawMaterialAdjustmentService adjustmentService) {
        this.adjustmentService = adjustmentService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('RAW_MATERIAL_READ')")
    public PagedResponse<RawMaterialStockDtos.AdjustmentDto> list(
            @RequestHeader(value = "X-Plant-Id", required = false) Long headerPlantId,
            @RequestParam(required = false) Long plantId,
            @RequestParam(required = false) RawMaterialAdjustment.Status status,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return adjustmentService.list(plantId != null ? plantId : headerPlantId, status, pageable);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('RAW_MATERIAL_PURCHASE_CREATE') or hasAuthority('RAW_MATERIAL_WRITE') or hasAuthority('RAW_MATERIAL_ADJUST_APPROVE')")
    public RawMaterialStockDtos.AdjustmentDto create(
            @RequestHeader(value = "X-Plant-Id", required = false) Long headerPlantId,
            @Valid @RequestBody RawMaterialStockDtos.CreateAdjustmentRequest request) {
        return adjustmentService.createRequest(headerPlantId, request);
    }

    @PostMapping("/{id}/approve")
    @PreAuthorize("hasAuthority('RAW_MATERIAL_ADJUST_APPROVE')")
    public RawMaterialStockDtos.AdjustmentDto approve(@PathVariable Long id, Authentication authentication) {
        return adjustmentService.approve(id, authentication.getName());
    }

    @PostMapping("/{id}/reject")
    @PreAuthorize("hasAuthority('RAW_MATERIAL_ADJUST_APPROVE')")
    public RawMaterialStockDtos.AdjustmentDto reject(
            @PathVariable Long id,
            @Valid @RequestBody RawMaterialStockDtos.RejectAdjustmentRequest request,
            Authentication authentication) {
        return adjustmentService.reject(id, authentication.getName(), request.rejectionReason());
    }
}
