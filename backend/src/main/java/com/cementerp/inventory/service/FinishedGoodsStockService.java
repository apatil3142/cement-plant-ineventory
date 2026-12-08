package com.cementerp.inventory.service;

import com.cementerp.catalog.dto.CatalogDtos;
import com.cementerp.catalog.entity.Product;
import com.cementerp.catalog.service.ProductService;
import com.cementerp.common.exception.BusinessRuleException;
import com.cementerp.common.exception.InsufficientStockException;
import com.cementerp.common.pagination.PagedResponse;
import com.cementerp.common.plant.Plant;
import com.cementerp.common.plant.PlantService;
import com.cementerp.inventory.dto.InventoryDtos;
import com.cementerp.inventory.entity.FinishedGoodsStock;
import com.cementerp.inventory.entity.InventoryTransaction;
import com.cementerp.inventory.repository.FinishedGoodsStockRepository;
import com.cementerp.inventory.repository.InventoryTransactionRepository;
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
public class FinishedGoodsStockService {

    private final FinishedGoodsStockRepository stockRepository;
    private final InventoryTransactionRepository transactionRepository;
    private final PlantService plantService;
    private final ProductService productService;

    public FinishedGoodsStockService(
            FinishedGoodsStockRepository stockRepository,
            InventoryTransactionRepository transactionRepository,
            PlantService plantService,
            ProductService productService) {
        this.stockRepository = stockRepository;
        this.transactionRepository = transactionRepository;
        this.plantService = plantService;
        this.productService = productService;
    }

    public record PlantStockTotals(
            Long plantId,
            String plantCode,
            int totalAvailableQty,
            int totalCuringQty,
            int totalReservedQty,
            int totalDamagedQty,
            BigDecimal totalValuation) {}

    @Transactional(readOnly = true)
    public PlantStockTotals getPlantTotals(Long plantId) {
        Plant plant = resolvePlant(plantId);
        List<FinishedGoodsStock> stocks = stockRepository.findAllByPlantId(plant.getId());

        int available = 0;
        int curing = 0;
        int reserved = 0;
        int damaged = 0;
        BigDecimal valuation = BigDecimal.ZERO;

        for (FinishedGoodsStock s : stocks) {
            available += s.getAvailableQty();
            curing += s.getCuringQty();
            reserved += s.getReservedQty();
            damaged += s.getDamagedQty();
            valuation = valuation.add(BigDecimal.valueOf(s.getTotalGoodQty())
                    .multiply(s.getAvgUnitCost())
                    .setScale(2, RoundingMode.HALF_UP));
        }

        return new PlantStockTotals(plant.getId(), plant.getCode(), available, curing, reserved, damaged, valuation);
    }

    @Transactional(readOnly = true)
    public InventoryDtos.FgStockOverviewDto getStockOverview(Long plantId, Long categoryId) {
        Plant plant = resolvePlant(plantId);
        List<CatalogDtos.ProductDto> activeProducts = productService.listAllActive();
        Map<Long, FinishedGoodsStock> stockMap = stockRepository.findAllByPlantId(plant.getId()).stream()
                .collect(Collectors.toMap(s -> s.getProduct().getId(), Function.identity()));

        List<InventoryDtos.FgStockItemDto> rows = activeProducts.stream()
                .filter(p -> categoryId == null || p.categoryId().equals(categoryId))
                .map(p -> {
                    FinishedGoodsStock s = stockMap.get(p.id());
                    int curing = s != null ? s.getCuringQty() : 0;
                    int avail = s != null ? s.getAvailableQty() : 0;
                    int res = s != null ? s.getReservedQty() : 0;
                    int dmg = s != null ? s.getDamagedQty() : 0;
                    int totalGood = curing + avail + res;
                    BigDecimal avgCost = s != null ? s.getAvgUnitCost() : BigDecimal.ZERO;
                    BigDecimal val = BigDecimal.valueOf(totalGood).multiply(avgCost).setScale(2, RoundingMode.HALF_UP);
                    return new InventoryDtos.FgStockItemDto(
                            p.id(), p.sku(), p.name(), p.categoryId(), p.categoryName(), p.unit(),
                            p.curingDays(), curing, avail, res, dmg, totalGood, avgCost, val, p.sellingPrice(),
                            s != null ? s.getUpdatedAt() : null);
                })
                .toList();

        int totalAvail = rows.stream().mapToInt(InventoryDtos.FgStockItemDto::availableQty).sum();
        int totalCuring = rows.stream().mapToInt(InventoryDtos.FgStockItemDto::curingQty).sum();
        int totalRes = rows.stream().mapToInt(InventoryDtos.FgStockItemDto::reservedQty).sum();
        int totalDmg = rows.stream().mapToInt(InventoryDtos.FgStockItemDto::damagedQty).sum();
        BigDecimal totalVal = rows.stream()
                .map(InventoryDtos.FgStockItemDto::stockValue)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return new InventoryDtos.FgStockOverviewDto(
                plant.getId(), plant.getCode(), totalAvail, totalCuring, totalRes, totalDmg, totalVal, rows);
    }

    @Transactional(readOnly = true)
    public PagedResponse<InventoryDtos.FgLedgerEntryDto> getLedger(
            Long plantId, Long productId, InventoryTransaction.TxnType txnType, Pageable pageable) {
        Plant plant = resolvePlant(plantId);
        return PagedResponse.from(
                transactionRepository.searchLedger(plant.getId(), productId, txnType, pageable)
                        .map(InventoryDtos.FgLedgerEntryDto::from));
    }

    @Transactional
    public FinishedGoodsStock creditFromProduction(
            Plant plant, Product product, int goodQty, BigDecimal batchUnitCost, Long batchId, String batchNo) {
        if (goodQty <= 0) {
            throw new BusinessRuleException("INVALID_GOOD_QTY", "Good quantity must be greater than zero");
        }
        FinishedGoodsStock stock = getOrCreateLocked(plant, product);
        recalculateAvgCostOnCredit(stock, goodQty, batchUnitCost);

        boolean goesToCuring = product.getCuringDays() > 0;
        if (goesToCuring) {
            stock.setCuringQty(stock.getCuringQty() + goodQty);
        } else {
            stock.setAvailableQty(stock.getAvailableQty() + goodQty);
        }
        FinishedGoodsStock saved = stockRepository.save(stock);

        appendLedger(plant, product,
                goesToCuring ? InventoryTransaction.TxnType.PRODUCTION_TO_CURING : InventoryTransaction.TxnType.PRODUCTION_IN,
                goodQty, saved.getTotalGoodQty(), batchUnitCost, "PRODUCTION_BATCH", batchId,
                goesToCuring
                        ? "Batch %s approved -> Curing yard (%dd)".formatted(batchNo, product.getCuringDays())
                        : "Batch %s approved -> Available stock".formatted(batchNo));
        return saved;
    }

    @Transactional
    public InventoryDtos.FgStockItemDto releaseFromCuring(Long headerPlantId, InventoryDtos.CuringReleaseRequest req) {
        Plant plant = resolvePlant(req.plantId() != null ? req.plantId() : headerPlantId);
        Product product = productService.getEntityOrThrow(req.productId());
        int qty = req.quantity();

        FinishedGoodsStock stock = stockRepository.findForUpdate(plant.getId(), product.getId())
                .orElseThrow(() -> new InsufficientStockException(product.getName() + " (curing)", 0, qty));
        if (stock.getCuringQty() < qty) {
            throw new InsufficientStockException(product.getName() + " (curing)", stock.getCuringQty(), qty);
        }

        stock.setCuringQty(stock.getCuringQty() - qty);
        stock.setAvailableQty(stock.getAvailableQty() + qty);
        FinishedGoodsStock saved = stockRepository.save(stock);

        appendLedger(plant, product, InventoryTransaction.TxnType.CURING_RELEASE,
                0, saved.getTotalGoodQty(), saved.getAvgUnitCost(), "CURING_RELEASE", saved.getId(),
                req.remarks() != null && !req.remarks().isBlank()
                        ? "Released %d blocks from curing -> available (%s)".formatted(qty, req.remarks().trim())
                        : "Released %d blocks from curing -> available".formatted(qty));

        BigDecimal val = BigDecimal.valueOf(saved.getTotalGoodQty()).multiply(saved.getAvgUnitCost()).setScale(2, RoundingMode.HALF_UP);
        return new InventoryDtos.FgStockItemDto(
                product.getId(), product.getSku(), product.getName(),
                product.getCategory().getId(), product.getCategory().getName(),
                product.getUnit(), product.getCuringDays(),
                saved.getCuringQty(), saved.getAvailableQty(), saved.getReservedQty(), saved.getDamagedQty(),
                saved.getTotalGoodQty(), saved.getAvgUnitCost(), val, product.getSellingPrice(), saved.getUpdatedAt());
    }

    @Transactional
    public void reserveForSales(Plant plant, Product product, int qty, Long salesOrderId, String orderNo) {
        FinishedGoodsStock stock = stockRepository.findForUpdate(plant.getId(), product.getId())
                .orElseThrow(() -> new InsufficientStockException(product.getName(), 0, qty));
        if (stock.getAvailableQty() < qty) {
            throw new InsufficientStockException(product.getName(), stock.getAvailableQty(), qty);
        }
        stock.setAvailableQty(stock.getAvailableQty() - qty);
        stock.setReservedQty(stock.getReservedQty() + qty);
        FinishedGoodsStock saved = stockRepository.save(stock);

        appendLedger(plant, product, InventoryTransaction.TxnType.SALES_RESERVATION,
                0, saved.getTotalGoodQty(), saved.getAvgUnitCost(), "SALES_ORDER", salesOrderId,
                "Reserved %d %s for %s".formatted(qty, product.getUnit(), orderNo));
    }

    @Transactional
    public void releaseSalesReservation(Plant plant, Product product, int qty, Long salesOrderId, String orderNo) {
        FinishedGoodsStock stock = stockRepository.findForUpdate(plant.getId(), product.getId())
                .orElseThrow(() -> new BusinessRuleException("RESERVATION_NOT_FOUND", "No reserved stock for " + product.getName()));
        if (stock.getReservedQty() < qty) {
            throw new BusinessRuleException("INVALID_UNRESERVE", "Reserved quantity is less than cancel quantity");
        }
        stock.setReservedQty(stock.getReservedQty() - qty);
        stock.setAvailableQty(stock.getAvailableQty() + qty);
        FinishedGoodsStock saved = stockRepository.save(stock);

        appendLedger(plant, product, InventoryTransaction.TxnType.SALES_UNRESERVATION,
                0, saved.getTotalGoodQty(), saved.getAvgUnitCost(), "SALES_ORDER", salesOrderId,
                "Released %d reserved %s from cancelled %s".formatted(qty, product.getUnit(), orderNo));
    }

    @Transactional
    public BigDecimal deductReservedForDispatch(Plant plant, Product product, int qty, Long dispatchId, String dispatchRef) {
        FinishedGoodsStock stock = stockRepository.findForUpdate(plant.getId(), product.getId())
                .orElseThrow(() -> new InsufficientStockException(product.getName() + " (reserved)", 0, qty));
        if (stock.getReservedQty() < qty) {
            throw new InsufficientStockException(product.getName() + " (reserved)", stock.getReservedQty(), qty);
        }
        BigDecimal cogsSnapshot = stock.getAvgUnitCost();
        stock.setReservedQty(stock.getReservedQty() - qty);
        FinishedGoodsStock saved = stockRepository.save(stock);

        appendLedger(plant, product, InventoryTransaction.TxnType.SALE_OUT,
                -qty, saved.getTotalGoodQty(), cogsSnapshot, "SALES_DISPATCH", dispatchId,
                "Dispatched %d %s (%s)".formatted(qty, product.getUnit(), dispatchRef));
        return cogsSnapshot;
    }

    @Transactional
    public BigDecimal directDeductForSale(Plant plant, Product product, int qty, Long dispatchId, String dispatchRef) {
        FinishedGoodsStock stock = stockRepository.findForUpdate(plant.getId(), product.getId())
                .orElseThrow(() -> new InsufficientStockException(product.getName(), 0, qty));
        if (stock.getAvailableQty() < qty) {
            throw new InsufficientStockException(product.getName(), stock.getAvailableQty(), qty);
        }
        BigDecimal cogsSnapshot = stock.getAvgUnitCost();
        stock.setAvailableQty(stock.getAvailableQty() - qty);
        FinishedGoodsStock saved = stockRepository.save(stock);

        appendLedger(plant, product, InventoryTransaction.TxnType.SALE_OUT,
                -qty, saved.getTotalGoodQty(), cogsSnapshot, "SALES_DISPATCH", dispatchId,
                "Direct sale dispatch %d %s (%s)".formatted(qty, product.getUnit(), dispatchRef));
        return cogsSnapshot;
    }

    @Transactional
    public void creditAdjustment(
            Plant plant, Product product, int qty, BigDecimal unitCost,
            InventoryTransaction.TxnType txnType, Long adjId, String remarks) {
        FinishedGoodsStock stock = getOrCreateLocked(plant, product);
        recalculateAvgCostOnCredit(stock, qty, unitCost);
        stock.setAvailableQty(stock.getAvailableQty() + qty);
        FinishedGoodsStock saved = stockRepository.save(stock);
        appendLedger(plant, product, txnType, qty, saved.getTotalGoodQty(), unitCost, "ADJUSTMENT", adjId, remarks);
    }

    @Transactional
    public void deductAdjustment(Plant plant, Product product, int qty, boolean markDamaged, Long adjId, String remarks) {
        FinishedGoodsStock stock = stockRepository.findForUpdate(plant.getId(), product.getId())
                .orElseThrow(() -> new InsufficientStockException(product.getName(), 0, qty));
        if (stock.getAvailableQty() < qty) {
            throw new InsufficientStockException(product.getName(), stock.getAvailableQty(), qty);
        }
        BigDecimal cost = stock.getAvgUnitCost();
        stock.setAvailableQty(stock.getAvailableQty() - qty);
        if (markDamaged) {
            stock.setDamagedQty(stock.getDamagedQty() + qty);
        }
        FinishedGoodsStock saved = stockRepository.save(stock);
        appendLedger(plant, product,
                markDamaged ? InventoryTransaction.TxnType.DAMAGE_OUT : InventoryTransaction.TxnType.ADJUSTMENT_OUT,
                -qty, saved.getTotalGoodQty(), cost, "ADJUSTMENT", adjId, remarks);
    }

    private FinishedGoodsStock getOrCreateLocked(Plant plant, Product product) {
        return stockRepository.findForUpdate(plant.getId(), product.getId())
                .orElseGet(() -> {
                    FinishedGoodsStock fresh = new FinishedGoodsStock();
                    fresh.setPlant(plant);
                    fresh.setProduct(product);
                    return stockRepository.saveAndFlush(fresh);
                });
    }

    private void recalculateAvgCostOnCredit(FinishedGoodsStock stock, int addedQty, BigDecimal addedUnitCost) {
        int oldTotal = stock.getTotalGoodQty();
        int newTotal = oldTotal + addedQty;
        BigDecimal oldVal = BigDecimal.valueOf(oldTotal).multiply(stock.getAvgUnitCost());
        BigDecimal addedVal = BigDecimal.valueOf(addedQty).multiply(addedUnitCost);
        BigDecimal newAvg = newTotal > 0
                ? oldVal.add(addedVal).divide(BigDecimal.valueOf(newTotal), 4, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;
        stock.setAvgUnitCost(newAvg);
    }

    private void appendLedger(
            Plant plant, Product product, InventoryTransaction.TxnType type,
            int qtyChange, int balanceAfter, BigDecimal unitCost,
            String refType, Long refId, String remarks) {
        InventoryTransaction txn = new InventoryTransaction();
        txn.setPlant(plant);
        txn.setProduct(product);
        txn.setTxnType(type);
        txn.setQtyChange(qtyChange);
        txn.setBalanceAfter(balanceAfter);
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
