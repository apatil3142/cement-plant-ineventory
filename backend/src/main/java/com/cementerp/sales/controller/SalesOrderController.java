package com.cementerp.sales.controller;

import com.cementerp.common.pagination.PagedResponse;
import com.cementerp.sales.dto.SalesOrderDtos;
import com.cementerp.sales.entity.SalesOrder;
import com.cementerp.sales.service.SalesOrderService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/sales/orders")
public class SalesOrderController {

    private final SalesOrderService salesOrderService;

    public SalesOrderController(SalesOrderService salesOrderService) {
        this.salesOrderService = salesOrderService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('SALES_READ')")
    public PagedResponse<SalesOrderDtos.SalesOrderSummaryDto> list(
            @RequestHeader(value = "X-Plant-Id", required = false) Long headerPlantId,
            @RequestParam(required = false) Long plantId,
            @RequestParam(required = false) SalesOrder.Status status,
            @RequestParam(required = false) Long customerId,
            @RequestParam(required = false) String search,
            @PageableDefault(size = 20, sort = "orderDate", direction = Sort.Direction.DESC) Pageable pageable) {
        return salesOrderService.listOrders(
                plantId != null ? plantId : headerPlantId, status, customerId, search, pageable);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('SALES_READ')")
    public SalesOrderDtos.SalesOrderDetailDto getDetail(@PathVariable Long id) {
        return salesOrderService.getOrderDetail(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('SALES_WRITE') or hasAuthority('SALES_DISPATCH')")
    public SalesOrderDtos.SalesOrderDetailDto create(
            @RequestHeader(value = "X-Plant-Id", required = false) Long headerPlantId,
            @Valid @RequestBody SalesOrderDtos.CreateSalesOrderRequest request) {
        return salesOrderService.createOrder(headerPlantId, request);
    }

    @PostMapping("/{id}/dispatch")
    @PreAuthorize("hasAuthority('SALES_DISPATCH')")
    public SalesOrderDtos.SalesOrderDetailDto recordDispatch(
            @PathVariable Long id,
            @Valid @RequestBody SalesOrderDtos.RecordDispatchRequest request) {
        return salesOrderService.recordDispatch(id, request);
    }

    @PostMapping("/{id}/cancel")
    @PreAuthorize("hasAuthority('SALES_WRITE')")
    public SalesOrderDtos.SalesOrderDetailDto cancel(@PathVariable Long id) {
        return salesOrderService.cancelOrder(id);
    }
}
