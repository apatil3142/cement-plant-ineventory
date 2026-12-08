package com.cementerp.catalog.dto;

import com.cementerp.catalog.entity.Product;
import com.cementerp.catalog.entity.ProductBomItem;
import com.cementerp.catalog.entity.ProductCategory;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public final class CatalogDtos {

    private CatalogDtos() {
    }

    public record ProductCategoryDto(
            Long id,
            String name,
            String description,
            boolean active,
            Instant updatedAt) {

        public static ProductCategoryDto from(ProductCategory category) {
            return new ProductCategoryDto(
                    category.getId(),
                    category.getName(),
                    category.getDescription(),
                    category.isActive(),
                    category.getUpdatedAt());
        }
    }

    public record UpsertCategoryRequest(
            @NotBlank @Size(max = 100) String name,
            @Size(max = 255) String description,
            Boolean active) {
    }

    public record ProductDto(
            Long id,
            Long categoryId,
            String categoryName,
            String sku,
            String name,
            String dimensions,
            BigDecimal weightKg,
            String unit,
            BigDecimal sellingPrice,
            int curingDays,
            String hsnCode,
            boolean active,
            Instant updatedAt) {

        public static ProductDto from(Product p) {
            return new ProductDto(
                    p.getId(),
                    p.getCategory().getId(),
                    p.getCategory().getName(),
                    p.getSku(),
                    p.getName(),
                    p.getDimensions(),
                    p.getWeightKg(),
                    p.getUnit(),
                    p.getSellingPrice(),
                    p.getCuringDays(),
                    p.getHsnCode(),
                    p.isActive(),
                    p.getUpdatedAt());
        }
    }

    public record UpsertProductRequest(
            @NotNull Long categoryId,
            @NotBlank @Size(max = 50) String sku,
            @NotBlank @Size(max = 150) String name,
            @Size(max = 100) String dimensions,
            @DecimalMin(value = "0.000") BigDecimal weightKg,
            @NotBlank @Size(max = 30) String unit,
            @NotNull @DecimalMin(value = "0.00") BigDecimal sellingPrice,
            @Min(0) Integer curingDays,
            @Size(max = 20) String hsnCode,
            Boolean active) {
    }

    public record BomItemDto(
            Long id,
            Long rawMaterialId,
            String rawMaterialCode,
            String rawMaterialName,
            String baseUnit,
            BigDecimal qtyPerUnit,
            String notes) {

        public static BomItemDto from(ProductBomItem item) {
            return new BomItemDto(
                    item.getId(),
                    item.getRawMaterial().getId(),
                    item.getRawMaterial().getCode(),
                    item.getRawMaterial().getName(),
                    item.getRawMaterial().getBaseUnit(),
                    item.getQtyPerUnit(),
                    item.getNotes());
        }
    }

    public record BomItemRequest(
            @NotNull Long rawMaterialId,
            @NotNull @DecimalMin(value = "0.000001") BigDecimal qtyPerUnit,
            @Size(max = 255) String notes) {
    }

    public record ReplaceBomRequest(@NotNull @Valid List<BomItemRequest> items) {
    }
}
