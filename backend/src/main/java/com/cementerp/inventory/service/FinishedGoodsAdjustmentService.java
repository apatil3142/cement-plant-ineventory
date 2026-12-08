package com.cementerp.inventory.service;

import com.cementerp.catalog.entity.Product;
import com.cementerp.catalog.service.ProductService;
import com.cementerp.common.exception.BusinessRuleException;
import com.cementerp.common.exception.ResourceNotFoundException;
import com.cementerp.common.pagination.PagedResponse;
import com.cementerp.common.plant.Plant;
import com.cementerp.common.plant.PlantService;
import com.cementerp.inventory.dto.InventoryDtos;
import com.cementerp.inventory.entity.FinishedGoodsAdjustment;
import com.cementerp.inventory.entity.InventoryTransaction;
import com.cementerp.inventory.repository.FinishedGoodsAdjustmentRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class FinishedGoodsAdjustmentService {

    private final FinishedGoodsAdjustmentRepository adjustmentRepository;
    private final PlantService plantService;
    private final ProductService productService;
    private final FinishedGoodsStockService stockService;

    public FinishedGoodsAdjustmentService(
            FinishedGoodsAdjustmentRepository adjustmentRepository,
            PlantService plantService,
            ProductService productService,
            FinishedGoodsStockService stockService) {
        this.adjustmentRepository = adjustmentRepository;
        this.plantService = plantService;
        this.productService = productService;
        this.stockService = stockService;
    }

    @Transactional(readOnly = true)
    public PagedResponse<InventoryDtos.FgAdjustmentDto> list(
            Long plantId, FinishedGoodsAdjustment.Status status, Pageable pageable) {
        Plant plant = resolvePlant(plantId);
        return PagedResponse.from(
                adjustmentRepository.searchByPlant(plant.getId(), status, pageable)
                        .map(InventoryDtos.FgAdjustmentDto::from));
    }

    @Transactional
    public InventoryDtos.FgAdjustmentDto createRequest(
            Long headerPlantId, InventoryDtos.CreateFgAdjustmentRequest req) {
        Plant plant = resolvePlant(req.plantId() != null ? req.plantId() : headerPlantId);
        Product product = productService.getEntityOrThrow(req.productId());

        if ((req.adjustmentType() == FinishedGoodsAdjustment.AdjustmentType.OPENING_BALANCE
                || req.adjustmentType() == FinishedGoodsAdjustment.AdjustmentType.ADD)
                && req.unitCost() == null) {
            throw new BusinessRuleException("UNIT_COST_REQUIRED", "Unit cost is required for OPENING_BALANCE or ADD adjustments");
        }

        FinishedGoodsAdjustment adj = new FinishedGoodsAdjustment();
        adj.setPlant(plant);
        adj.setProduct(product);
        adj.setAdjustmentType(req.adjustmentType());
        adj.setQuantity(req.quantity());
        adj.setUnitCost(req.unitCost() != null ? req.unitCost().setScale(4, RoundingMode.HALF_UP) : null);
        adj.setReason(req.reason().trim());
        adj.setStatus(FinishedGoodsAdjustment.Status.PENDING);

        return InventoryDtos.FgAdjustmentDto.from(adjustmentRepository.save(adj));
    }

    @Transactional
    public InventoryDtos.FgAdjustmentDto approve(Long id, String approverUsername) {
        FinishedGoodsAdjustment adj = adjustmentRepository.findWithDetailsById(id)
                .orElseThrow(() -> new ResourceNotFoundException("FinishedGoodsAdjustment", id));
        if (adj.getStatus() != FinishedGoodsAdjustment.Status.PENDING) {
            throw new BusinessRuleException("ADJUSTMENT_NOT_PENDING", "Adjustment is already " + adj.getStatus());
        }

        switch (adj.getAdjustmentType()) {
            case OPENING_BALANCE -> stockService.creditAdjustment(
                    adj.getPlant(), adj.getProduct(), adj.getQuantity(),
                    adj.getUnitCost() != null ? adj.getUnitCost() : BigDecimal.ZERO,
                    InventoryTransaction.TxnType.OPENING_BALANCE, adj.getId(),
                    "Opening Balance: " + adj.getReason());
            case ADD -> stockService.creditAdjustment(
                    adj.getPlant(), adj.getProduct(), adj.getQuantity(),
                    adj.getUnitCost() != null ? adj.getUnitCost() : BigDecimal.ZERO,
                    InventoryTransaction.TxnType.ADJUSTMENT_IN, adj.getId(),
                    "FG Stock Adjustment (+): " + adj.getReason());
            case DEDUCT -> stockService.deductAdjustment(
                    adj.getPlant(), adj.getProduct(), adj.getQuantity(), false, adj.getId(),
                    "FG Stock Adjustment (-): " + adj.getReason());
            case DAMAGE_WRITE_OFF -> stockService.deductAdjustment(
                    adj.getPlant(), adj.getProduct(), adj.getQuantity(), true, adj.getId(),
                    "Damaged Stock Write-Off: " + adj.getReason());
        }

        adj.setStatus(FinishedGoodsAdjustment.Status.APPROVED);
        adj.setApprovedBy(approverUsername);
        adj.setApprovedAt(Instant.now());
        return InventoryDtos.FgAdjustmentDto.from(adjustmentRepository.save(adj));
    }

    @Transactional
    public InventoryDtos.FgAdjustmentDto reject(Long id, String approverUsername, String rejectionReason) {
        FinishedGoodsAdjustment adj = adjustmentRepository.findWithDetailsById(id)
                .orElseThrow(() -> new ResourceNotFoundException("FinishedGoodsAdjustment", id));
        if (adj.getStatus() != FinishedGoodsAdjustment.Status.PENDING) {
            throw new BusinessRuleException("ADJUSTMENT_NOT_PENDING", "Adjustment is already " + adj.getStatus());
        }
        adj.setStatus(FinishedGoodsAdjustment.Status.REJECTED);
        adj.setApprovedBy(approverUsername);
        adj.setApprovedAt(Instant.now());
        adj.setRejectionReason(rejectionReason.trim());
        return InventoryDtos.FgAdjustmentDto.from(adjustmentRepository.save(adj));
    }

    private Plant resolvePlant(Long plantId) {
        return plantId != null ? plantService.getActivePlantOrThrow(plantId) : plantService.getDefaultPlantOrThrow();
    }
}
