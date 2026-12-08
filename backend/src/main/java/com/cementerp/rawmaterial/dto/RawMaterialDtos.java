package com.cementerp.rawmaterial.dto;

import com.cementerp.rawmaterial.entity.RawMaterial;
import com.cementerp.rawmaterial.entity.Supplier;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;

public final class RawMaterialDtos {

    private RawMaterialDtos() {
    }

    public record RawMaterialDto(
            Long id,
            String code,
            String name,
            String baseUnit,
            String defaultPurchaseUnit,
            BigDecimal purchaseToBaseFactor,
            BigDecimal minStockLevel,
            boolean active,
            Instant updatedAt) {

        public static RawMaterialDto from(RawMaterial rm) {
            return new RawMaterialDto(
                    rm.getId(),
                    rm.getCode(),
                    rm.getName(),
                    rm.getBaseUnit(),
                    rm.getDefaultPurchaseUnit(),
                    rm.getPurchaseToBaseFactor(),
                    rm.getMinStockLevel(),
                    rm.isActive(),
                    rm.getUpdatedAt());
        }
    }

    public record UpsertRawMaterialRequest(
            @NotBlank @Size(max = 50) String code,
            @NotBlank @Size(max = 150) String name,
            @NotBlank @Size(max = 30) String baseUnit,
            @Size(max = 30) String defaultPurchaseUnit,
            @DecimalMin(value = "0.0001") BigDecimal purchaseToBaseFactor,
            @DecimalMin(value = "0.0000") BigDecimal minStockLevel,
            Boolean active) {
    }

    public record SupplierDto(
            Long id,
            String name,
            String contactPerson,
            String phone,
            String email,
            String address,
            String taxId,
            BigDecimal outstandingPayable,
            boolean active,
            Instant updatedAt) {

        public static SupplierDto from(Supplier s) {
            return new SupplierDto(
                    s.getId(),
                    s.getName(),
                    s.getContactPerson(),
                    s.getPhone(),
                    s.getEmail(),
                    s.getAddress(),
                    s.getTaxId(),
                    s.getOutstandingPayable(),
                    s.isActive(),
                    s.getUpdatedAt());
        }
    }

    public record UpsertSupplierRequest(
            @NotBlank @Size(max = 150) String name,
            @Size(max = 120) String contactPerson,
            @Size(max = 30) String phone,
            @Email @Size(max = 150) String email,
            @Size(max = 300) String address,
            @Size(max = 50) String taxId,
            Boolean active) {
    }
}
