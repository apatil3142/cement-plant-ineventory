package com.cementerp.sales.repository;

import com.cementerp.sales.entity.SalesOrder;
import jakarta.persistence.LockModeType;
import java.time.LocalDate;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SalesOrderRepository extends JpaRepository<SalesOrder, Long> {

    @EntityGraph(attributePaths = {"plant", "customer", "items", "items.product"})
    Optional<SalesOrder> findWithDetailsById(Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @EntityGraph(attributePaths = {"plant", "customer", "items", "items.product"})
    @Query("SELECT o FROM SalesOrder o WHERE o.id = :id")
    Optional<SalesOrder> findForUpdateById(@Param("id") Long id);

    @EntityGraph(attributePaths = {"customer", "items"})
    @Query("SELECT o FROM SalesOrder o WHERE o.plant.id = :plantId "
            + "AND (:status IS NULL OR o.status = :status) "
            + "AND (:customerId IS NULL OR o.customer.id = :customerId) "
            + "AND (:search IS NULL OR :search = '' "
            + "OR LOWER(o.orderNo) LIKE LOWER(CONCAT('%', :search, '%')) "
            + "OR LOWER(o.customer.name) LIKE LOWER(CONCAT('%', :search, '%')))")
    Page<SalesOrder> searchByPlant(
            @Param("plantId") Long plantId,
            @Param("status") SalesOrder.Status status,
            @Param("customerId") Long customerId,
            @Param("search") String search,
            Pageable pageable);

    long countByOrderDate(LocalDate orderDate);
}
