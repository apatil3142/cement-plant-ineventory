package com.cementerp.rawmaterial;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.cementerp.common.exception.InsufficientStockException;
import com.cementerp.common.plant.Plant;
import com.cementerp.common.plant.PlantService;
import com.cementerp.rawmaterial.entity.RawMaterial;
import com.cementerp.rawmaterial.entity.RawMaterialStock;
import com.cementerp.rawmaterial.entity.RawMaterialTransaction;
import com.cementerp.rawmaterial.repository.RawMaterialRepository;
import com.cementerp.rawmaterial.repository.RawMaterialStockRepository;
import com.cementerp.rawmaterial.repository.RawMaterialTransactionRepository;
import com.cementerp.rawmaterial.service.RawMaterialStockService;
import java.math.BigDecimal;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class RawMaterialStockServiceTest {

    @Mock
    private RawMaterialStockRepository stockRepository;
    @Mock
    private RawMaterialTransactionRepository transactionRepository;
    @Mock
    private RawMaterialRepository rawMaterialRepository;
    @Mock
    private PlantService plantService;

    private RawMaterialStockService stockService;
    private Plant plant;
    private RawMaterial cement;

    @BeforeEach
    void setUp() {
        stockService = new RawMaterialStockService(
                stockRepository, transactionRepository, rawMaterialRepository, plantService);

        plant = new Plant();
        plant.setCode("PLANT-01");
        plant.setName("Main Plant");

        cement = new RawMaterial();
        cement.setCode("RM-OPC53");
        cement.setName("OPC 53 Cement");
        cement.setBaseUnit("KG");
    }

    @Test
    void shouldRecalculateMovingWeightedAverageCostOnCredit() {
        RawMaterialStock existing = new RawMaterialStock();
        existing.setPlant(plant);
        existing.setRawMaterial(cement);
        existing.setCurrentQty(new BigDecimal("100.0000"));
        existing.setWeightedAvgCost(new BigDecimal("8.0000"));

        when(stockRepository.findForUpdate(any(), any())).thenReturn(Optional.of(existing));
        when(stockRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        // Add 100 KG @ 10.00 -> new qty 200 KG, new MWAC = (800 + 1000) / 200 = 9.0000
        RawMaterialStock updated = stockService.creditStock(
                plant,
                cement,
                new BigDecimal("100"),
                new BigDecimal("10"),
                RawMaterialTransaction.TxnType.PURCHASE_IN,
                "PURCHASE",
                10L,
                "Test purchase");

        assertThat(updated.getCurrentQty()).isEqualByComparingTo("200.0000");
        assertThat(updated.getWeightedAvgCost()).isEqualByComparingTo("9.0000");

        ArgumentCaptor<RawMaterialTransaction> txnCaptor = ArgumentCaptor.forClass(RawMaterialTransaction.class);
        verify(transactionRepository).save(txnCaptor.capture());
        assertThat(txnCaptor.getValue().getQtyChange()).isEqualByComparingTo("100.0000");
        assertThat(txnCaptor.getValue().getBalanceAfter()).isEqualByComparingTo("200.0000");
    }

    @Test
    void shouldBlockNegativeStockOnDeduction() {
        RawMaterialStock existing = new RawMaterialStock();
        existing.setPlant(plant);
        existing.setRawMaterial(cement);
        existing.setCurrentQty(new BigDecimal("50.0000"));
        existing.setWeightedAvgCost(new BigDecimal("8.5000"));

        when(stockRepository.findForUpdate(any(), any())).thenReturn(Optional.of(existing));

        assertThatThrownBy(() -> stockService.deductStock(
                plant,
                cement,
                new BigDecimal("75"),
                RawMaterialTransaction.TxnType.CONSUMPTION_OUT,
                "PRODUCTION_BATCH",
                1L,
                "Over consumption"))
                .isInstanceOf(InsufficientStockException.class);

        verify(stockRepository, never()).save(any());
        verify(transactionRepository, never()).save(any());
    }

    @Test
    void shouldReturnWeightedAvgCostSnapshotOnValidDeduction() {
        RawMaterialStock existing = new RawMaterialStock();
        existing.setPlant(plant);
        existing.setRawMaterial(cement);
        existing.setCurrentQty(new BigDecimal("120.0000"));
        existing.setWeightedAvgCost(new BigDecimal("7.2500"));

        when(stockRepository.findForUpdate(any(), any())).thenReturn(Optional.of(existing));
        when(stockRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        BigDecimal unitCostSnapshot = stockService.deductStock(
                plant,
                cement,
                new BigDecimal("20"),
                RawMaterialTransaction.TxnType.ADJUSTMENT_OUT,
                "ADJUSTMENT",
                5L,
                "Cycle count variance");

        assertThat(unitCostSnapshot).isEqualByComparingTo("7.2500");
        assertThat(existing.getCurrentQty()).isEqualByComparingTo("100.0000");

        ArgumentCaptor<RawMaterialTransaction> txnCaptor = ArgumentCaptor.forClass(RawMaterialTransaction.class);
        verify(transactionRepository).save(txnCaptor.capture());
        assertThat(txnCaptor.getValue().getQtyChange()).isEqualByComparingTo("-20.0000");
        assertThat(txnCaptor.getValue().getBalanceAfter()).isEqualByComparingTo("100.0000");
    }
}
