package com.cementerp.sales.repository;

import com.cementerp.sales.entity.SalesDispatch;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SalesDispatchRepository extends JpaRepository<SalesDispatch, Long> {

    @EntityGraph(attributePaths = {"items", "items.product"})
    List<SalesDispatch> findAllBySalesOrderIdOrderByCreatedAtDesc(Long salesOrderId);

    long countByDispatchDate(LocalDate dispatchDate);
}
