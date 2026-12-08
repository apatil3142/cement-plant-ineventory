package com.cementerp.inventory;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.cementerp.catalog.entity.Product;
import com.cementerp.catalog.entity.ProductCategory;
import com.cementerp.catalog.service.ProductService;
import com.cementerp.common.exception.InsufficientStockException;
import com.cementerp.common.plant.Plant;
import com.cementerp.common.plant.PlantService;
import com.cementerp.inventory.dto.InventoryDtos;
import com.cementerp.inventory.entity.FinishedGoodsStock;
import com.cementerp.inventory.repository.FinishedGoodsStockRepository;
import com.cementerp.inventory.repository.InventoryTransactionRepository;
import com.cementerp.inventory.service.FinishedGoodsStockService;
import java.math.BigDecimal;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class FinishedGoodsStockServiceTest {

    @Mock private FinishedGoodsStockRepository stockRepository;
    @Mock private InventoryTransactionRepository transactionRepository;
    @Mock private PlantService plantService;
    @Mock private ProductService productService;

    private FinishedGoodsStockService stockService;
    private Plant plant;
    private Product block;

    @BeforeEach
    void setUp() {
        stockService = new FinishedGoodsStockService(stockRepository, transactionRepository, plantService, productService);

        plant = new Plant();
        plant.setCode("PLANT-01");
        plant.setName("Main Plant");

        ProductCategory cat = new ProductCategory();
        cat.setName("Solid Blocks");

        block = new Product();
        block.setCategory(cat);
        block.setSku("BLK-6IN");
        block.setName("6-Inch Solid Block");
        block.setUnit("PCS");
        block.setCuringDays(7);
        block.setSellingPrice(new BigDecimal("42.00"));
    }

    @Test
    void shouldReleaseFromCuringToAvailableAndPreserveTotalGood() {
        FinishedGoodsStock stock = new FinishedGoodsStock();
        stock.setPlant(plant);
        stock.setProduct(block);
        stock.setCuringQty(200);
        stock.setAvailableQty(50);
        stock.setAvgUnitCost(new BigDecimal("21.5000"));

        when(plantService.getDefaultPlantOrThrow()).thenReturn(plant);
        when(productService.getEntityOrThrow(1L)).thenReturn(block);
        when(stockRepository.findForUpdate(any(), any())).thenReturn(Optional.of(stock));
        when(stockRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        InventoryDtos.FgStockItemDto result = stockService.releaseFromCuring(
                null, new InventoryDtos.CuringReleaseRequest(null, 1L, 120, "7-day curing done"));

        assertThat(result.curingQty()).isEqualTo(80);
        assertThat(result.availableQty()).isEqualTo(170);
        assertThat(result.totalGoodQty()).isEqualTo(250);
        verify(transactionRepository).save(any());
    }

    @Test
    void shouldBlockNegativeStockOnSalesReservation() {
        FinishedGoodsStock stock = new FinishedGoodsStock();
        stock.setPlant(plant);
        stock.setProduct(block);
        stock.setAvailableQty(40);

        when(stockRepository.findForUpdate(any(), any())).thenReturn(Optional.of(stock));

        assertThatThrownBy(() -> stockService.reserveForSales(plant, block, 100, 1L, "SO-001"))
                .isInstanceOf(InsufficientStockException.class);

        verify(stockRepository, never()).save(any());
    }

    @Test
    void shouldDeductAvailableAndIncrementDamagedOnDamageWriteOff() {
        FinishedGoodsStock stock = new FinishedGoodsStock();
        stock.setPlant(plant);
        stock.setProduct(block);
        stock.setAvailableQty(100);
        stock.setDamagedQty(5);
        stock.setAvgUnitCost(new BigDecimal("20.0000"));

        when(stockRepository.findForUpdate(any(), any())).thenReturn(Optional.of(stock));
        when(stockRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        stockService.deductAdjustment(plant, block, 15, true, 9L, "Forklift pallet breakage");

        assertThat(stock.getAvailableQty()).isEqualTo(85);
        assertThat(stock.getDamagedQty()).isEqualTo(20);
        verify(transactionRepository).save(any());
    }
}
