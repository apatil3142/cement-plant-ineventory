package com.cementerp.mold.dto;

import com.cementerp.mold.entity.Mold;
import com.cementerp.mold.entity.MoldMaintenance;
import com.cementerp.mold.entity.MoldUsage;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

public final class MoldDtos {
    private MoldDtos() {}

    public record ProductLink(Long id, String sku, String name) {}

    public record MoldResponse(
            Long id,
            Long plantId,
            String plantCode,
            String moldCode,
            String name,
            String category,
            int cavityCapacity,
            Mold.Status status,
            Mold.Condition condition,
            int totalCyclesUsed,
            int maintenanceCycleLimit,
            boolean maintenanceDue,
            boolean active,
            List<ProductLink> compatibleProducts,
            Instant updatedAt) {

        public static MoldResponse fromEntity(Mold mold) {
            var products = mold.getCompatibleProducts().stream()
                    .map(p -> new ProductLink(p.getId(), p.getSku(), p.getName()))
                    .sorted(Comparator.comparing(ProductLink::name))
                    .toList();
            return new MoldResponse(
                    mold.getId(),
                    mold.getPlant().getId(),
                    mold.getPlant().getCode(),
                    mold.getMoldCode(),
                    mold.getName(),
                    mold.getCategory(),
                    mold.getCavityCapacity(),
                    mold.getStatus(),
                    mold.getCondition(),
                    mold.getTotalCyclesUsed(),
                    mold.getMaintenanceCycleLimit(),
                    mold.getTotalCyclesUsed() >= mold.getMaintenanceCycleLimit(),
                    mold.isActive(),
                    products,
                    mold.getUpdatedAt());
        }
    }

    public record SaveMoldRequest(
            Long plantId,
            @NotBlank @Size(max = 50) String moldCode,
            @NotBlank @Size(max = 120) String name,
            @Size(max = 80) String category,
            @NotNull @Min(1) Integer cavityCapacity,
            Mold.Status status,
            Mold.Condition condition,
            @Min(1) Integer maintenanceCycleLimit,
            Set<Long> compatibleProductIds,
            Boolean active) {}

    public record MoldUsageDto(
            Long id,
            Long productionBatchId,
            int cyclesRun,
            LocalDate usedDate,
            String shift,
            String notes,
            Instant createdAt,
            String createdBy) {

        public static MoldUsageDto from(MoldUsage u) {
            return new MoldUsageDto(
                    u.getId(),
                    u.getProductionBatchId(),
                    u.getCyclesRun(),
                    u.getUsedDate(),
                    u.getShift(),
                    u.getNotes(),
                    u.getCreatedAt(),
                    u.getCreatedBy());
        }
    }

    public record LogMaintenanceRequest(
            @NotNull LocalDate serviceDate,
            @NotNull MoldMaintenance.MaintenanceType maintenanceType,
            @DecimalMin("0.00") BigDecimal cost,
            boolean resetCycleCounter,
            Mold.Status newStatus,
            Mold.Condition newCondition,
            @Size(max = 500) String notes) {}

    public record MoldMaintenanceDto(
            Long id,
            LocalDate serviceDate,
            MoldMaintenance.MaintenanceType maintenanceType,
            BigDecimal cost,
            boolean resetCycleCounter,
            String notes,
            Instant createdAt,
            String createdBy) {

        public static MoldMaintenanceDto from(MoldMaintenance m) {
            return new MoldMaintenanceDto(
                    m.getId(),
                    m.getServiceDate(),
                    m.getMaintenanceType(),
                    m.getCost(),
                    m.isResetCycleCounter(),
                    m.getNotes(),
                    m.getCreatedAt(),
                    m.getCreatedBy());
        }
    }
}
