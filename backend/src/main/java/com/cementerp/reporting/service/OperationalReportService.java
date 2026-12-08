package com.cementerp.reporting.service;

import com.cementerp.common.plant.Plant;
import com.cementerp.common.plant.PlantService;
import com.cementerp.reporting.dto.OperationalReportDtos;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Date;
import java.time.LocalDate;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OperationalReportService {

    private final JdbcTemplate jdbcTemplate;
    private final PlantService plantService;

    public OperationalReportService(JdbcTemplate jdbcTemplate, PlantService plantService) {
        this.jdbcTemplate = jdbcTemplate;
        this.plantService = plantService;
    }

    @Transactional(readOnly = true)
    public OperationalReportDtos.OperationalReportSummary getOperationalReport(
            Long plantId, LocalDate fromDate, LocalDate toDate) {
        Plant plant = plantId != null ? plantService.getActivePlantOrThrow(plantId) : plantService.getDefaultPlantOrThrow();
        LocalDate end = toDate != null ? toDate : LocalDate.now();
        LocalDate start = fromDate != null ? fromDate : end.minusDays(29);

        List<OperationalReportDtos.DailyProductionRow> dailyProduction = queryDailyProduction(plant.getId(), start, end);
        List<OperationalReportDtos.RawMaterialConsumptionRow> rmConsumption = queryRmConsumption(plant.getId(), start, end);
        List<OperationalReportDtos.ProductSalesRow> productSales = queryProductSales(plant.getId(), start, end);

        int totalGood = dailyProduction.stream().mapToInt(OperationalReportDtos.DailyProductionRow::goodQty).sum();
        int totalLoss = dailyProduction.stream()
                .mapToInt(r -> r.defectiveQty() + r.wastageQty())
                .sum();
        int totalMolded = totalGood + totalLoss;
        BigDecimal avgWastage = totalMolded > 0
                ? BigDecimal.valueOf(totalLoss * 100.0 / totalMolded).setScale(2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;

        int totalDispatched = productSales.stream().mapToInt(OperationalReportDtos.ProductSalesRow::dispatchedQty).sum();
        BigDecimal totalRevenue = productSales.stream()
                .map(OperationalReportDtos.ProductSalesRow::salesRevenue)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
        BigDecimal totalCogs = productSales.stream()
                .map(OperationalReportDtos.ProductSalesRow::cogsAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
        BigDecimal grossProfit = totalRevenue.subtract(totalCogs).setScale(2, RoundingMode.HALF_UP);

        return new OperationalReportDtos.OperationalReportSummary(
                plant.getId(),
                plant.getCode(),
                start,
                end,
                totalGood,
                totalLoss,
                avgWastage,
                totalDispatched,
                totalRevenue,
                totalCogs,
                grossProfit,
                dailyProduction,
                rmConsumption,
                productSales);
    }

    private List<OperationalReportDtos.DailyProductionRow> queryDailyProduction(Long plantId, LocalDate from, LocalDate to) {
        String sql = """
                SELECT po.production_date,
                       COALESCE(SUM(pb.good_qty), 0) AS good_qty,
                       COALESCE(SUM(pb.defective_qty), 0) AS defective_qty,
                       COALESCE(SUM(pb.wastage_qty), 0) AS wastage_qty,
                       COALESCE(SUM(pb.material_cost + pb.overhead_cost), 0) AS total_cost
                FROM production_orders po
                JOIN production_batches pb ON pb.production_order_id = po.id
                WHERE po.plant_id = ?
                  AND po.status = 'APPROVED'
                  AND po.production_date BETWEEN ? AND ?
                GROUP BY po.production_date
                ORDER BY po.production_date ASC
                """;

        return jdbcTemplate.query(sql, (rs, rowNum) -> {
            int good = rs.getInt("good_qty");
            int def = rs.getInt("defective_qty");
            int waste = rs.getInt("wastage_qty");
            int total = good + def + waste;
            BigDecimal eff = total > 0
                    ? BigDecimal.valueOf(good * 100.0 / total).setScale(2, RoundingMode.HALF_UP)
                    : BigDecimal.ZERO;
            return new OperationalReportDtos.DailyProductionRow(
                    rs.getDate("production_date").toLocalDate(),
                    good,
                    def,
                    waste,
                    eff,
                    rs.getBigDecimal("total_cost").setScale(2, RoundingMode.HALF_UP));
        }, plantId, Date.valueOf(from), Date.valueOf(to));
    }

    private List<OperationalReportDtos.RawMaterialConsumptionRow> queryRmConsumption(Long plantId, LocalDate from, LocalDate to) {
        String sql = """
                SELECT rm.id, rm.code, rm.name, rm.base_unit,
                       COALESCE(SUM(mc.planned_qty), 0) AS planned_qty,
                       COALESCE(SUM(mc.actual_qty), 0) AS actual_qty,
                       COALESCE(SUM(mc.total_cost), 0) AS total_cost
                FROM material_consumptions mc
                JOIN production_batches pb ON pb.id = mc.production_batch_id
                JOIN production_orders po ON po.id = pb.production_order_id
                JOIN raw_materials rm ON rm.id = mc.raw_material_id
                WHERE po.plant_id = ?
                  AND po.status <> 'CANCELLED'
                  AND po.production_date BETWEEN ? AND ?
                GROUP BY rm.id, rm.code, rm.name, rm.base_unit
                ORDER BY total_cost DESC
                """;

        return jdbcTemplate.query(sql, (rs, rowNum) -> {
            BigDecimal planned = rs.getBigDecimal("planned_qty").setScale(4, RoundingMode.HALF_UP);
            BigDecimal actual = rs.getBigDecimal("actual_qty").setScale(4, RoundingMode.HALF_UP);
            return new OperationalReportDtos.RawMaterialConsumptionRow(
                    rs.getLong("id"),
                    rs.getString("code"),
                    rs.getString("name"),
                    rs.getString("base_unit"),
                    planned,
                    actual,
                    actual.subtract(planned).setScale(4, RoundingMode.HALF_UP),
                    rs.getBigDecimal("total_cost").setScale(2, RoundingMode.HALF_UP));
        }, plantId, Date.valueOf(from), Date.valueOf(to));
    }

    private List<OperationalReportDtos.ProductSalesRow> queryProductSales(Long plantId, LocalDate from, LocalDate to) {
        String sql = """
                SELECT p.id, p.sku, p.name, p.unit,
                       COALESCE(SUM(sdi.dispatched_qty), 0) AS dispatched_qty,
                       COALESCE(SUM(sdi.dispatched_qty * soi.unit_price), 0) AS sales_revenue,
                       COALESCE(SUM(sdi.dispatched_qty * sdi.unit_cogs_snapshot), 0) AS cogs_amount
                FROM sales_dispatch_items sdi
                JOIN sales_dispatches sd ON sd.id = sdi.dispatch_id
                JOIN sales_orders so ON so.id = sd.sales_order_id
                JOIN sales_order_items soi ON soi.id = sdi.sales_order_item_id
                JOIN products p ON p.id = sdi.product_id
                WHERE so.plant_id = ?
                  AND so.status <> 'CANCELLED'
                  AND sd.dispatch_date BETWEEN ? AND ?
                GROUP BY p.id, p.sku, p.name, p.unit
                ORDER BY sales_revenue DESC
                """;

        return jdbcTemplate.query(sql, (rs, rowNum) -> {
            BigDecimal rev = rs.getBigDecimal("sales_revenue").setScale(2, RoundingMode.HALF_UP);
            BigDecimal cogs = rs.getBigDecimal("cogs_amount").setScale(2, RoundingMode.HALF_UP);
            return new OperationalReportDtos.ProductSalesRow(
                    rs.getLong("id"),
                    rs.getString("sku"),
                    rs.getString("name"),
                    rs.getString("unit"),
                    rs.getInt("dispatched_qty"),
                    rev,
                    cogs,
                    rev.subtract(cogs).setScale(2, RoundingMode.HALF_UP));
        }, plantId, Date.valueOf(from), Date.valueOf(to));
    }
}
