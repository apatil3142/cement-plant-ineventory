package com.cementerp.rawmaterial.service;

import com.cementerp.common.exception.BusinessRuleException;
import com.cementerp.common.exception.InsufficientStockException;
import com.cementerp.common.pagination.PagedResponse;
import com.cementerp.common.plant.Plant;
import com.cementerp.common.plant.PlantService;
import com.cementerp.rawmaterial.dto.RawMaterialStockDtos;
import com.cementerp.rawmaterial.entity.RawMaterial;
import com.cementerp.rawmaterial.entity.RawMaterialStock;
import com.cementerp.rawmaterial.entity.RawMaterialTransaction;
import com.cementerp.rawmaterial.repository.RawMaterialRepository;
import com.cementerp.rawmaterial.repository.RawMaterialStockRepository;
import com.cementerp.rawmaterial.repository.RawMaterialTransactionRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RawMaterialStockService {

    private final RawMaterialStockRepository stockRepository;
    private final RawMaterialTransactionRepository transactionRepository;
    private final RawMaterialRepository rawMaterialRepository;
    private final PlantService plantService;

    public RawMaterialStockService(
            RawMaterialStockRepository stockRepository,
            RawMaterialTransactionRepository transactionRepository,
            RawMaterialRepository rawMaterialRepository,
            PlantService plantService) {
        this.stockRepository = stockRepository;
        this.transactionRepository = transactionRepository;
        this.rawMaterialRepository = rawMaterialRepository;
        this.plantService = plantService;
    }

    @Transactional(readOnly = true)
    public RawMaterialStockDtos.StockOverviewDto getStockOverview(Long plantId, boolean alertsOnly) {
        Plant plant = resolvePlant(plantId);
        List<RawMaterial> activeMaterials = rawMaterialRepository.findAllByActiveTrueOrderByNameAsc();
        Map<Long, RawMaterialStock> stockMap = stockRepository.findAllByPlantId(plant.getId()).stream()
                .collect(Collectors.toMap(s -> s.getRawMaterial().getId(), Function.identity()));

        List<RawMaterialStockDtos.StockSummaryDto> allRows = activeMaterials.stream()
                .map(rm -> {
                    RawMaterialStock stock = stockMap.get(rm.getId());
                    BigDecimal qty = stock != null ? stock.getCurrentQty() : BigDecimal.ZERO;
                    BigDecimal avgCost = stock != null ? stock.getWeightedAvgCost() : BigDecimal.ZERO;
                    BigDecimal value = qty.multiply(avgCost).setScale(2, RoundingMode.HALF_UP);
                    boolean lowStock = rm.getMinStockLevel().compareTo(BigDecimal.ZERO) > 0
                            && qty.compareTo(rm.getMinStockLevel()) <= 0;
                    return new RawMaterialStockDtos.StockSummaryDto(
                            rm.getId(),
                            rm.getCode(),
                            rm.getName(),
                            rm.getBaseUnit(),
                            qty,
                            avgCost,
                            value,
                            rm.getMinStockLevel(),
                            lowStock,
                            stock != null ? stock.getUpdatedAt() : null);
                })
                .toList();

        int lowStockCount = (int) allRows.stream().filter(RawMaterialStockDtos.StockSummaryDto::lowStock).count();
        BigDecimal totalValuation = allRows.stream()
                .map(RawMaterialStockDtos.StockSummaryDto::stockValue)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        List<RawMaterialStockDtos.StockSummaryDto> filtered = alertsOnly
                ? allRows.stream().filter(RawMaterialStockDtos.StockSummaryDto::lowStock).toList()
                : allRows;

        return new RawMaterialStockDtos.StockOverviewDto(
                plant.getId(),
                plant.getCode(),
                allRows.size(),
                lowStockCount,
                totalValuation,
                filtered);
    }

    @Transactional(readOnly = true)
    public PagedResponse<RawMaterialStockDtos.LedgerEntryDto> getLedger(
            Long plantId, Long rawMaterialId, RawMaterialTransaction.TxnType txnType, Pageable pageable) {
        Plant plant = resolvePlant(plantId);
        return PagedResponse.from(
                transactionRepository.searchLedger(plant.getId(), rawMaterialId, txnType, pageable)
                        .map(RawMaterialStockDtos.LedgerEntryDto::from));
    }

    /**
     * Atomically credits raw material stock in base units, recalculates Moving Weighted Average Cost (MWAC),
     * and appends an immutable ledger entry.
     */
    @Transactional
    public RawMaterialStock creditStock(
            Plant plant,
            RawMaterial rawMaterial,
            BigDecimal baseQty,
            BigDecimal baseUnitCost,
            RawMaterialTransaction.TxnType txnType,
            String refType,
            Long refId,
            String remarks) {
        if (baseQty == null || baseQty.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessRuleException("INVALID_QUANTITY", "Credit quantity must be greater than zero");
        }
        if (baseUnitCost == null || baseUnitCost.compareTo(BigDecimal.ZERO) < 0) {
            throw new BusinessRuleException("INVALID_UNIT_COST", "Unit cost cannot be negative");
        }

        RawMaterialStock stock = getOrCreateLockedStock(plant, rawMaterial);
        BigDecimal oldQty = stock.getCurrentQty();
        BigDecimal oldAvg = stock.getWeightedAvgCost();
        BigDecimal newQty = oldQty.add(baseQty).setScale(4, RoundingMode.HALF_UP);

        BigDecimal totalValue = oldQty.multiply(oldAvg).add(baseQty.multiply(baseUnitCost));
        BigDecimal newAvg = newQty.compareTo(BigDecimal.ZERO) > 0
                ? totalValue.divide(newQty, 4, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;

        stock.setCurrentQty(newQty);
        stock.setWeightedAvgCost(newAvg);
        RawMaterialStock saved = stockRepository.save(stock);

        appendLedger(plant, rawMaterial, txnType, baseQty, newQty, baseUnitCost, refType, refId, remarks);
        return saved;
    }

    /**
     * Atomically deducts raw material stock in base units with strict zero-negative enforcement.
     * Returns the weighted average unit cost snapshot at time of deduction (used by Production COGS & Adjustments).
     */
    @Transactional
    public BigDecimal deductStock(
            Plant plant,
            RawMaterial rawMaterial,
            BigDecimal baseQty,
            RawMaterialTransaction.TxnType txnType,
            String refType,
            Long refId,
            String remarks) {
        if (baseQty == null || baseQty.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessRuleException("INVALID_QUANTITY", "Deduction quantity must be greater than zero");
        }

        RawMaterialStock stock = stockRepository.findForUpdate(plant.getId(), rawMaterial.getId())
                .orElseThrow(() -> new InsufficientStockException(rawMaterial.getName(), BigDecimal.ZERO, baseQty));

        if (stock.getCurrentQty().compareTo(baseQty) < 0) {
            throw new InsufficientStockException(rawMaterial.getName(), stock.getCurrentQty(), baseQty);
        }

        BigDecimal unitCostSnapshot = stock.getWeightedAvgCost();
        BigDecimal newQty = stock.getCurrentQty().subtract(baseQty).setScale(4, RoundingMode.HALF_UP);
        stock.setCurrentQty(newQty);
        stockRepository.save(stock);

        appendLedger(plant, rawMaterial, txnType, baseQty.negate(), newQty, unitCostSnapshot, refType, refId, remarks);
        return unitCostSnapshot;
    }

    private RawMaterialStock getOrCreateLockedStock(Plant plant, RawMaterial rawMaterial) {
        return stockRepository.findForUpdate(plant.getId(), rawMaterial.getId())
                .orElseGet(() -> {
                    RawMaterialStock fresh = new RawMaterialStock();
                    fresh.setPlant(plant);
                    fresh.setRawMaterial(rawMaterial);
                    fresh.setCurrentQty(BigDecimal.ZERO);
                    fresh.setWeightedAvgCost(BigDecimal.ZERO);
                    return stockRepository.saveAndFlush(fresh);
                });
    }

    private void appendLedger(
            Plant plant,
            RawMaterial rawMaterial,
            RawMaterialTransaction.TxnType txnType,
            BigDecimal qtyChange,
            BigDecimal balanceAfter,
            BigDecimal unitCost,
            String refType,
            Long refId,
            String remarks) {
        RawMaterialTransaction txn = new RawMaterialTransaction();
        txn.setPlant(plant);
        txn.setRawMaterial(rawMaterial);
        txn.setTxnType(txnType);
        txn.setQtyChange(qtyChange.setScale(4, RoundingMode.HALF_UP));
        txn.setBalanceAfter(balanceAfter.setScale(4, RoundingMode.HALF_UP));
        txn.setUnitCost(unitCost.setScale(4, RoundingMode.HALF_UP));
        txn.setRefType(refType);
        txn.setRefId(refId);
        txn.setRemarks(remarks);
        txn.setCreatedBy(currentUsername());
        transactionRepository.save(txn);
    }

    private Plant resolvePlant(Long plantId) {
        return plantId != null ? plantService.getActivePlantOrThrow(plantId) : plantService.getDefaultPlantOrThrow();
    }

    private String currentUsername() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null && auth.isAuthenticated() && auth.getName() != null ? auth.getName() : "system";
    }
}
