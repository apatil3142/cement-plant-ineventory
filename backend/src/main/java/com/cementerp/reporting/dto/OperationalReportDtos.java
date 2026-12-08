package com.cementerp.reporting.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public final class OperationalReportDtos {
    private OperationalReportDtos() {}

    public record DailyProductionRow(
            LocalDate productionDate,
            int goodQty,
            int defectiveQty,
            int wastageQty,
            BigDecimal efficiencyPercent,
            BigDecimal totalProductionCost) {}

    public record RawMaterialConsumptionRow(
            Long rawMaterialId,
            String code,
            String name,
            String baseUnit,
            BigDecimal plannedQty,
            BigDecimal actualQty,
            BigDecimal varianceQty,
            BigDecimal totalCost) {}

    public record ProductSalesRow(
            Long productId,
            String sku,
            String name,
            String unit,
            int dispatchedQty,
            BigDecimal salesRevenue,
            BigDecimal cogsAmount,
            BigDecimal grossProfit) {}

    public record OperationalReportSummary(
            Long plantId,
            String plantCode,
            LocalDate fromDate,
            LocalDate toDate,
            int totalGoodProduced,
            int totalLossUnits,
            BigDecimal avgWastagePercent,
            int totalBlocksDispatched,
            BigDecimal totalSalesRevenue,
            BigDecimal totalCogs,
            BigDecimal estimatedGrossProfit,
            List<DailyProductionRow> dailyProduction,
            List<RawMaterialConsumptionRow> rawMaterialConsumption,
            List<ProductSalesRow> productSales) {}
}
