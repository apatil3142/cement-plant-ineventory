package com.cementerp.mold.controller;

import com.cementerp.common.pagination.PagedResponse;
import com.cementerp.mold.dto.MoldDtos;
import com.cementerp.mold.entity.Mold;
import com.cementerp.mold.service.MoldService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/molds")
public class MoldController {

    private final MoldService moldService;

    public MoldController(MoldService moldService) {
        this.moldService = moldService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('MOLD_READ')")
    public PagedResponse<MoldDtos.MoldResponse> list(
            @RequestHeader(value = "X-Plant-Id", required = false) Long headerPlantId,
            @RequestParam(required = false) Long plantId,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Mold.Status status,
            @RequestParam(required = false) Boolean active,
            @PageableDefault(size = 20, sort = "moldCode", direction = Sort.Direction.ASC) Pageable pageable) {
        return moldService.search(plantId != null ? plantId : headerPlantId, search, status, active, pageable);
    }

    @GetMapping("/active")
    @PreAuthorize("hasAuthority('MOLD_READ') or hasAuthority('PRODUCTION_READ')")
    public List<MoldDtos.MoldResponse> listActive(
            @RequestHeader(value = "X-Plant-Id", required = false) Long headerPlantId,
            @RequestParam(required = false) Long plantId) {
        return moldService.listActiveByPlant(plantId != null ? plantId : headerPlantId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('MOLD_WRITE')")
    public MoldDtos.MoldResponse create(
            @RequestHeader(value = "X-Plant-Id", required = false) Long headerPlantId,
            @Valid @RequestBody MoldDtos.SaveMoldRequest request) {
        return moldService.create(headerPlantId, request);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('MOLD_WRITE')")
    public MoldDtos.MoldResponse update(
            @PathVariable Long id,
            @RequestHeader(value = "X-Plant-Id", required = false) Long headerPlantId,
            @Valid @RequestBody MoldDtos.SaveMoldRequest request) {
        return moldService.update(id, headerPlantId, request);
    }

    @GetMapping("/{id}/usage")
    @PreAuthorize("hasAuthority('MOLD_READ')")
    public List<MoldDtos.MoldUsageDto> listUsage(@PathVariable Long id) {
        return moldService.listUsageHistory(id);
    }

    @GetMapping("/{id}/maintenance")
    @PreAuthorize("hasAuthority('MOLD_READ')")
    public List<MoldDtos.MoldMaintenanceDto> listMaintenance(@PathVariable Long id) {
        return moldService.listMaintenanceHistory(id);
    }

    @PostMapping("/{id}/maintenance")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('MOLD_MAINTENANCE_LOG') or hasAuthority('MOLD_WRITE')")
    public MoldDtos.MoldMaintenanceDto logMaintenance(
            @PathVariable Long id,
            @Valid @RequestBody MoldDtos.LogMaintenanceRequest request) {
        return moldService.logMaintenance(id, request);
    }
}
