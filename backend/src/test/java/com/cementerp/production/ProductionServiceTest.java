package com.cementerp.production;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.cementerp.catalog.entity.Product;
import com.cementerp.catalog.entity.ProductCategory;
import com.cementerp.catalog.service.ProductService;
import com.cementerp.common.exception.BusinessRuleException;
import com.cementerp.common.plant.Plant;
import com.cementerp.common.plant.PlantService;
import com.cementerp.inventory.service.FinishedGoodsStockService;
import com.cementerp.mold.entity.Mold;
import com.cementerp.mold.service.MoldService;
import com.cementerp.production.dto.ProductionDtos;
import com.cementerp.production.entity.ProductionBatch;
import com.cementerp.production.entity.ProductionOrder;
import com.cementerp.production.repository.MaterialConsumptionRepository;
import com.cementerp.production.repository.ProductionBatchRepository;
import com.cementerp.production.repository.ProductionOrderRepository;
import com.cementerp.production.service.ProductionService;
import com.cementerp.rawmaterial.service.RawMaterialService;
import com.cementerp.rawmaterial.service.RawMaterialStockService;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ProductionServiceTest {

    @Mock private ProductionOrderRepository orderRepository;
    @Mock private ProductionBatchRepository batchRepository;
    @Mock private MaterialConsumptionRepository consumptionRepository;
    @Mock private PlantService plantService;
    @Mock private ProductService productService;
    @Mock private MoldService moldService;
    @Mock private RawMaterialService rawMaterialService;
    @Mock private RawMaterialStockService rawMaterialStockService;
    @Mock private FinishedGoodsStockService finishedGoodsStockService;

    private ProductionService productionService;
    private ProductionOrder order;
    private ProductionBatch batch;

    @BeforeEach
    void setUp() {
        productionService = new ProductionService(
                orderRepository,
                batchRepository,
                consumptionRepository,
                plantService,
                productService,
                moldService,
                rawMaterialService,
                rawMaterialStockService,
                finishedGoodsStockService);

        Plant plant = new Plant();
        plant.setCode("PLANT-01");
        plant.setName("Main Plant");

        ProductCategory cat = new ProductCategory();
        cat.setName("Solid Blocks");

        Product product = new Product();
        product.setCategory(cat);
        product.setSku("BLK-6IN");
        product.setName("6-Inch Solid Block");
        product.setCuringDays(7);

        Mold mold = new Mold();
        mold.setPlant(plant);
        mold.setMoldCode("MLD-01");
        mold.setName("4-Cavity Mold");
        mold.setCavityCapacity(4);

        order = new ProductionOrder();
        order.setPlant(plant);
        order.setOrderNo("PRD-20261125-0001");
        order.setProduct(product);
        order.setMold(mold);
        order.setPlannedQty(100);
        order.setProductionDate(LocalDate.of(2026, 11, 25));
        order.setShift(ProductionOrder.Shift.MORNING);
        order.setStatus(ProductionOrder.Status.PENDING_APPROVAL);

        batch = new ProductionBatch();
        batch.setProductionOrder(order);
        batch.setBatchNo("BAT-20261125-0001");
        batch.setGoodQty(95);
        batch.setDefectiveQty(3);
        batch.setWastageQty(2);
        batch.setMaterialCost(new BigDecimal("1700.00"));
        batch.setOverheadCost(new BigDecimal("200.00"));
        batch.setApprovalStatus(ProductionBatch.ApprovalStatus.PENDING_APPROVAL);
    }

    @Test
    void shouldCreditFinishedGoodsAndRecordMoldCyclesOnManagerApproval() {
        when(batchRepository.findForUpdateByOrderId(1L)).thenReturn(Optional.of(batch));
        when(orderRepository.findWithDetailsById(1L)).thenReturn(Optional.of(order));
        when(batchRepository.findFirstByProductionOrderIdOrderByIdAsc(1L)).thenReturn(Optional.of(batch));
        when(productService.getBom(any())).thenReturn(List.of());
        when(consumptionRepository.findAllByProductionBatchIdOrderByIdAsc(any())).thenReturn(List.of());

        productionService.approveOrder(1L, "manager_1");

        // (1700 + 200) / 95 good blocks = 20.0000 per block (absorbs defective & wastage)
        assertThat(batch.getUnitCost()).isEqualByComparingTo("20.0000");
        assertThat(batch.getApprovalStatus()).isEqualTo(ProductionBatch.ApprovalStatus.APPROVED);
        assertThat(order.getStatus()).isEqualTo(ProductionOrder.Status.APPROVED);
        assertThat(batch.getCuringReadyDate()).isEqualTo(LocalDate.of(2026, 12, 2));

        verify(finishedGoodsStockService).creditFromProduction(
                eq(order.getPlant()),
                eq(order.getProduct()),
                eq(95),
                eq(new BigDecimal("20.0000")),
                any(),
                eq("BAT-20261125-0001"));

        // Mold cycles run on total molded units = 95 + 3 + 2 = 100
        verify(moldService).recordBatchUsage(
                any(),
                any(),
                eq(100),
                eq(LocalDate.of(2026, 11, 25)),
                eq("MORNING"),
                eq("BAT-20261125-0001"));
    }

    @Test
    void shouldRejectApprovalWhenBatchNotPendingApproval() {
        order.setStatus(ProductionOrder.Status.IN_PROGRESS);
        batch.setApprovalStatus(ProductionBatch.ApprovalStatus.IN_PROGRESS);
        when(batchRepository.findForUpdateByOrderId(1L)).thenReturn(Optional.of(batch));

        assertThatThrownBy(() -> productionService.approveOrder(1L, "manager_1"))
                .isInstanceOf(BusinessRuleException.class);

        verifyNoInteractions(finishedGoodsStockService);
        verifyNoInteractions(moldService);
    }

    @Test
    void shouldRejectZeroTotalOutputSubmission() {
        order.setStatus(ProductionOrder.Status.IN_PROGRESS);
        when(batchRepository.findForUpdateByOrderId(1L)).thenReturn(Optional.of(batch));

        assertThatThrownBy(() -> productionService.submitOutputForApproval(
                1L, new ProductionDtos.SubmitOutputRequest(0, 0, 0, BigDecimal.ZERO)))
                .isInstanceOf(BusinessRuleException.class);
    }
}
