package com.cementerp.rawmaterial.service;

import com.cementerp.common.exception.BusinessRuleException;
import com.cementerp.common.exception.ResourceNotFoundException;
import com.cementerp.common.pagination.PagedResponse;
import com.cementerp.common.plant.Plant;
import com.cementerp.common.plant.PlantService;
import com.cementerp.rawmaterial.dto.RawMaterialStockDtos;
import com.cementerp.rawmaterial.entity.RawMaterial;
import com.cementerp.rawmaterial.entity.RawMaterialAdjustment;
import com.cementerp.rawmaterial.entity.RawMaterialTransaction;
import com.cementerp.rawmaterial.repository.RawMaterialAdjustmentRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RawMaterialAdjustmentService {

    private final RawMaterialAdjustmentRepository adjustmentRepository;
    private final RawMaterialService rawMaterialService;
    private final RawMaterialStockService stockService;
    private final PlantService plantService;

    public RawMaterialAdjustmentService(
            RawMaterialAdjustmentRepository adjustmentRepository,
            RawMaterialService rawMaterialService,
            RawMaterialStockService stockService,
            PlantService plantService) {
        this.adjustmentRepository = adjustmentRepository;
        this.rawMaterialService = rawMaterialService;
        this.stockService = stockService;
        this.plantService = plantService;
    }

    @Transactional(readOnly = true)
    public PagedResponse<RawMaterialStockDtos.AdjustmentDto> list(
            Long plantId, RawMaterialAdjustment.Status status, Pageable pageable) {
        Plant plant = resolvePlant(plantId);
        return PagedResponse.from(
                adjustmentRepository.searchByPlant(plant.getId(), status, pageable)
                        .map(RawMaterialStockDtos.AdjustmentDto::from));
    }

    @Transactional
    public RawMaterialStockDtos.AdjustmentDto createRequest(
            Long headerPlantId, RawMaterialStockDtos.CreateAdjustmentRequest request) {
        Plant plant = resolvePlant(request.plantId() != null ? request.plantId() : headerPlantId);
        RawMaterial rm = rawMaterialService.getEntityOrThrow(request.rawMaterialId());

        if ((request.adjustmentType() == RawMaterialAdjustment.AdjustmentType.OPENING_BALANCE
                || request.adjustmentType() == RawMaterialAdjustment.AdjustmentType.ADD)
                && request.unitCost() == null) {
            throw new BusinessRuleException("UNIT_COST_REQUIRED", "Unit cost (per base unit) is required for ADD or OPENING_BALANCE adjustments");
        }

        RawMaterialAdjustment adj = new RawMaterialAdjustment();
        adj.setPlant(plant);
        adj.setRawMaterial(rm);
        adj.setAdjustmentType(request.adjustmentType());
        adj.setQuantity(request.quantity().setScale(4, RoundingMode.HALF_UP));
        adj.setUnitCost(request.unitCost() != null ? request.unitCost().setScale(4, RoundingMode.HALF_UP) : null);
        adj.setReason(request.reason().trim());
        adj.setStatus(RawMaterialAdjustment.Status.PENDING);

        return RawMaterialStockDtos.AdjustmentDto.from(adjustmentRepository.save(adj));
    }

    @Transactional
    public RawMaterialStockDtos.AdjustmentDto approve(Long id, String approverUsername) {
        RawMaterialAdjustment adj = adjustmentRepository.findWithDetailsById(id)
                .orElseThrow(() -> new ResourceNotFoundException("RawMaterialAdjustment", id));
        if (adj.getStatus() != RawMaterialAdjustment.Status.PENDING) {
            throw new BusinessRuleException("ADJUSTMENT_NOT_PENDING", "Adjustment is already " + adj.getStatus());
        }

        switch (adj.getAdjustmentType()) {
            case OPENING_BALANCE -> stockService.creditStock(
                    adj.getPlant(),
                    adj.getRawMaterial(),
                    adj.getQuantity(),
                    adj.getUnitCost() != null ? adj.getUnitCost() : BigDecimal.ZERO,
                    RawMaterialTransaction.TxnType.OPENING_BALANCE,
                    "ADJUSTMENT",
                    adj.getId(),
                    "Opening Balance: " + adj.getReason());
            case ADD -> stockService.creditStock(
                    adj.getPlant(),
                    adj.getRawMaterial(),
                    adj.getQuantity(),
                    adj.getUnitCost() != null ? adj.getUnitCost() : BigDecimal.ZERO,
                    RawMaterialTransaction.TxnType.ADJUSTMENT_IN,
                    "ADJUSTMENT",
                    adj.getId(),
                    "Stock Adjustment (+): " + adj.getReason());
            case DEDUCT -> stockService.deductStock(
                    adj.getPlant(),
                    adj.getRawMaterial(),
                    adj.getQuantity(),
                    RawMaterialTransaction.TxnType.ADJUSTMENT_OUT,
                    "ADJUSTMENT",
                    adj.getId(),
                    "Stock Adjustment (-): " + adj.getReason());
        }

        adj.setStatus(RawMaterialAdjustment.Status.APPROVED);
        adj.setApprovedBy(approverUsername);
        adj.setApprovedAt(Instant.now());
        return RawMaterialStockDtos.AdjustmentDto.from(adjustmentRepository.save(adj));
    }

    @Transactional
    public RawMaterialStockDtos.AdjustmentDto reject(Long id, String approverUsername, String rejectionReason) {
        RawMaterialAdjustment adj = adjustmentRepository.findWithDetailsById(id)
                .orElseThrow(() -> new ResourceNotFoundException("RawMaterialAdjustment", id));
        if (adj.getStatus() != RawMaterialAdjustment.Status.PENDING) {
            throw new BusinessRuleException("ADJUSTMENT_NOT_PENDING", "Adjustment is already " + adj.getStatus());
        }
        adj.setStatus(RawMaterialAdjustment.Status.REJECTED);
        adj.setApprovedBy(approverUsername);
        adj.setApprovedAt(Instant.now());
        adj.setRejectionReason(rejectionReason.trim());
        return RawMaterialStockDtos.AdjustmentDto.from(adjustmentRepository.save(adj));
    }

    private Plant resolvePlant(Long plantId) {
        return plantId != null ? plantService.getActivePlantOrThrow(plantId) : plantService.getDefaultPlantOrThrow();
    }
}
