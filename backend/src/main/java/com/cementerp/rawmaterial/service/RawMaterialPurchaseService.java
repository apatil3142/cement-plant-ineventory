package com.cementerp.rawmaterial.service;

import com.cementerp.common.exception.BusinessRuleException;
import com.cementerp.common.exception.ResourceNotFoundException;
import com.cementerp.common.pagination.PagedResponse;
import com.cementerp.common.plant.Plant;
import com.cementerp.common.plant.PlantService;
import com.cementerp.rawmaterial.dto.RawMaterialStockDtos;
import com.cementerp.rawmaterial.entity.RawMaterial;
import com.cementerp.rawmaterial.entity.RawMaterialPurchase;
import com.cementerp.rawmaterial.entity.RawMaterialPurchaseItem;
import com.cementerp.rawmaterial.entity.RawMaterialTransaction;
import com.cementerp.rawmaterial.entity.Supplier;
import com.cementerp.rawmaterial.repository.RawMaterialPurchaseRepository;
import com.cementerp.rawmaterial.repository.SupplierRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RawMaterialPurchaseService {

    private static final DateTimeFormatter DATE_SEQ_FMT = DateTimeFormatter.ofPattern("yyyyMMdd");

    private final RawMaterialPurchaseRepository purchaseRepository;
    private final SupplierService supplierService;
    private final SupplierRepository supplierRepository;
    private final RawMaterialService rawMaterialService;
    private final RawMaterialStockService stockService;
    private final PlantService plantService;

    public RawMaterialPurchaseService(
            RawMaterialPurchaseRepository purchaseRepository,
            SupplierService supplierService,
            SupplierRepository supplierRepository,
            RawMaterialService rawMaterialService,
            RawMaterialStockService stockService,
            PlantService plantService) {
        this.purchaseRepository = purchaseRepository;
        this.supplierService = supplierService;
        this.supplierRepository = supplierRepository;
        this.rawMaterialService = rawMaterialService;
        this.stockService = stockService;
        this.plantService = plantService;
    }

    @Transactional(readOnly = true)
    public PagedResponse<RawMaterialStockDtos.PurchaseSummaryDto> list(
            Long plantId, Long supplierId, LocalDate fromDate, LocalDate toDate, String search, Pageable pageable) {
        Plant plant = resolvePlant(plantId);
        return PagedResponse.from(
                purchaseRepository.searchByPlant(plant.getId(), supplierId, fromDate, toDate, search, pageable)
                        .map(RawMaterialStockDtos.PurchaseSummaryDto::from));
    }

    @Transactional(readOnly = true)
    public RawMaterialStockDtos.PurchaseDetailDto getById(Long id) {
        RawMaterialPurchase purchase = purchaseRepository.findWithDetailsById(id)
                .orElseThrow(() -> new ResourceNotFoundException("RawMaterialPurchase", id));
        return RawMaterialStockDtos.PurchaseDetailDto.from(purchase);
    }

    @Transactional
    public RawMaterialStockDtos.PurchaseDetailDto recordPurchase(
            Long headerPlantId, RawMaterialStockDtos.CreatePurchaseRequest request) {
        Plant plant = resolvePlant(request.plantId() != null ? request.plantId() : headerPlantId);
        Supplier supplier = supplierService.getEntityOrThrow(request.supplierId());
        if (!supplier.isActive()) {
            throw new BusinessRuleException("SUPPLIER_INACTIVE", "Supplier is inactive: " + supplier.getName());
        }

        // Sort items by rawMaterialId ascending to ensure consistent lock order and prevent deadlocks
        List<RawMaterialStockDtos.CreatePurchaseItemRequest> sortedItems = request.items().stream()
                .sorted(Comparator.comparing(RawMaterialStockDtos.CreatePurchaseItemRequest::rawMaterialId))
                .toList();

        RawMaterialPurchase purchase = new RawMaterialPurchase();
        purchase.setPlant(plant);
        purchase.setSupplier(supplier);
        purchase.setPurchaseNo(generatePurchaseNo(request.purchaseDate()));
        purchase.setInvoiceNo(request.invoiceNo() != null && !request.invoiceNo().isBlank() ? request.invoiceNo().trim() : null);
        purchase.setPurchaseDate(request.purchaseDate());
        purchase.setNotes(request.notes() != null && !request.notes().isBlank() ? request.notes().trim() : null);

        BigDecimal subtotal = BigDecimal.ZERO;
        for (RawMaterialStockDtos.CreatePurchaseItemRequest itemReq : sortedItems) {
            RawMaterial rm = rawMaterialService.getEntityOrThrow(itemReq.rawMaterialId());
            if (!rm.isActive()) {
                throw new BusinessRuleException("RAW_MATERIAL_INACTIVE", "Raw material is inactive: " + rm.getName());
            }

            String purchaseUnit = itemReq.purchaseUnit().trim().toUpperCase();
            BigDecimal conversionFactor = resolveConversionFactor(rm, purchaseUnit, itemReq.conversionFactor());
            BigDecimal purchaseQty = itemReq.purchaseQty().setScale(4, RoundingMode.HALF_UP);
            BigDecimal baseQty = purchaseQty.multiply(conversionFactor).setScale(4, RoundingMode.HALF_UP);
            BigDecimal unitPrice = itemReq.unitPrice().setScale(4, RoundingMode.HALF_UP);
            BigDecimal lineTotal = purchaseQty.multiply(unitPrice).setScale(2, RoundingMode.HALF_UP);
            BigDecimal baseUnitCost = lineTotal.divide(baseQty, 4, RoundingMode.HALF_UP);

            RawMaterialPurchaseItem item = new RawMaterialPurchaseItem();
            item.setRawMaterial(rm);
            item.setPurchaseUnit(purchaseUnit);
            item.setPurchaseQty(purchaseQty);
            item.setConversionFactor(conversionFactor);
            item.setBaseQty(baseQty);
            item.setUnitPrice(unitPrice);
            item.setBaseUnitCost(baseUnitCost);
            item.setLineTotal(lineTotal);
            purchase.addItem(item);

            subtotal = subtotal.add(lineTotal);
        }

        BigDecimal taxAmount = request.taxAmount() != null
                ? request.taxAmount().setScale(2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        BigDecimal totalAmount = subtotal.add(taxAmount).setScale(2, RoundingMode.HALF_UP);

        purchase.setSubtotal(subtotal.setScale(2, RoundingMode.HALF_UP));
        purchase.setTaxAmount(taxAmount);
        purchase.setTotalAmount(totalAmount);

        RawMaterialPurchase saved = purchaseRepository.saveAndFlush(purchase);

        // Credit stock and write immutable ledger entries in deterministic ID order
        for (RawMaterialPurchaseItem item : saved.getItems()) {
            String remarks = "Purchase %s (%s %s -> %s %s)".formatted(
                    saved.getPurchaseNo(),
                    item.getPurchaseQty().stripTrailingZeros().toPlainString(),
                    item.getPurchaseUnit(),
                    item.getBaseQty().stripTrailingZeros().toPlainString(),
                    item.getRawMaterial().getBaseUnit());
            stockService.creditStock(
                    plant,
                    item.getRawMaterial(),
                    item.getBaseQty(),
                    item.getBaseUnitCost(),
                    RawMaterialTransaction.TxnType.PURCHASE_IN,
                    "PURCHASE",
                    saved.getId(),
                    remarks);
        }

        supplier.setOutstandingPayable(supplier.getOutstandingPayable().add(totalAmount));
        supplierRepository.save(supplier);

        return RawMaterialStockDtos.PurchaseDetailDto.from(saved);
    }

    private BigDecimal resolveConversionFactor(RawMaterial rm, String purchaseUnit, BigDecimal explicitFactor) {
        if (explicitFactor != null) {
            return explicitFactor.setScale(4, RoundingMode.HALF_UP);
        }
        if (purchaseUnit.equalsIgnoreCase(rm.getBaseUnit())) {
            return BigDecimal.ONE.setScale(4, RoundingMode.HALF_UP);
        }
        if (rm.getDefaultPurchaseUnit() != null && purchaseUnit.equalsIgnoreCase(rm.getDefaultPurchaseUnit())) {
            return rm.getPurchaseToBaseFactor().setScale(4, RoundingMode.HALF_UP);
        }
        throw new BusinessRuleException(
                "CONVERSION_FACTOR_REQUIRED",
                "Conversion factor is required when purchasing '%s' in unit '%s' (base unit: '%s')"
                        .formatted(rm.getName(), purchaseUnit, rm.getBaseUnit()));
    }

    private String generatePurchaseNo(LocalDate date) {
        long seq = purchaseRepository.countByPurchaseDate(date) + 1;
        return "PUR-" + DATE_SEQ_FMT.format(date) + "-" + String.format("%04d", seq);
    }

    private Plant resolvePlant(Long plantId) {
        return plantId != null ? plantService.getActivePlantOrThrow(plantId) : plantService.getDefaultPlantOrThrow();
    }
}
