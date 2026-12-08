package com.cementerp.reporting.controller;

import com.cementerp.reporting.dto.OperationalReportDtos;
import com.cementerp.reporting.service.OperationalReportService;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/reports")
public class OperationalReportController {

    private final OperationalReportService reportService;

    public OperationalReportController(OperationalReportService reportService) {
        this.reportService = reportService;
    }

    @GetMapping("/operational")
    @PreAuthorize("hasAuthority('REPORT_STOCK_VIEW') or hasAuthority('DASHBOARD_VIEW')")
    public OperationalReportDtos.OperationalReportSummary getOperationalReport(
            @RequestHeader(value = "X-Plant-Id", required = false) Long headerPlantId,
            @RequestParam(required = false) Long plantId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate) {
        return reportService.getOperationalReport(plantId != null ? plantId : headerPlantId, fromDate, toDate);
    }
}
