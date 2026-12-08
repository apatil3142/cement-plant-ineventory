package com.cementerp.production.controller;

import com.cementerp.common.pagination.PagedResponse;
import com.cementerp.production.dto.ProductionDtos;
import com.cementerp.production.entity.ProductionOrder;
import com.cementerp.production.service.ProductionService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/production/orders")
public class ProductionController {

    private final ProductionService productionService;

    public ProductionController(ProductionService productionService) {
        this.productionService = productionService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('PRODUCTION_READ')")
    public PagedResponse<ProductionDtos.OrderSummaryDto> list(
            @RequestHeader(value = "X-Plant-Id", required = false) Long headerPlantId,
            @RequestParam(required = false) Long plantId,
            @RequestParam(required = false) ProductionOrder.Status status,
            @RequestParam(required = false) String search,
            @PageableDefault(size = 20, sort = "productionDate", direction = Sort.Direction.DESC) Pageable pageable) {
        return productionService.listOrders(plantId != null ? plantId : headerPlantId, status, search, pageable);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('PRODUCTION_READ')")
    public ProductionDtos.OrderDetailDto getDetail(@PathVariable Long id) {
        return productionService.getOrderDetail(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('PRODUCTION_CREATE')")
    public ProductionDtos.OrderDetailDto create(
            @RequestHeader(value = "X-Plant-Id", required = false) Long headerPlantId,
            @Valid @RequestBody ProductionDtos.CreateOrderRequest request) {
        return productionService.createOrder(headerPlantId, request);
    }

    @PostMapping("/{id}/consumptions")
    @PreAuthorize("hasAuthority('PRODUCTION_CREATE')")
    public ProductionDtos.OrderDetailDto recordConsumption(
            @PathVariable Long id,
            @Valid @RequestBody ProductionDtos.RecordConsumptionRequest request) {
        return productionService.recordConsumption(id, request);
    }

    @PostMapping("/{id}/submit-output")
    @PreAuthorize("hasAuthority('PRODUCTION_CREATE')")
    public ProductionDtos.OrderDetailDto submitOutput(
            @PathVariable Long id,
            @Valid @RequestBody ProductionDtos.SubmitOutputRequest request) {
        return productionService.submitOutputForApproval(id, request);
    }

    @PostMapping("/{id}/approve")
    @PreAuthorize("hasAuthority('PRODUCTION_APPROVE')")
    public ProductionDtos.OrderDetailDto approve(@PathVariable Long id, Authentication authentication) {
        return productionService.approveOrder(id, authentication.getName());
    }

    @PostMapping("/{id}/reject")
    @PreAuthorize("hasAuthority('PRODUCTION_APPROVE')")
    public ProductionDtos.OrderDetailDto reject(
            @PathVariable Long id,
            @Valid @RequestBody ProductionDtos.RejectBatchRequest request) {
        return productionService.returnForCorrection(id, request.reason());
    }
}
