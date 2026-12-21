package com.duoc.ticketflow.repository;

import com.duoc.ticketflow.model.PurchaseOrder;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PurchaseOrderRepository extends JpaRepository<PurchaseOrder, Long> {
    Optional<PurchaseOrder> findByOrderCode(String orderCode);
    List<PurchaseOrder> findByUserIdOrderByCreatedAtDesc(String userId);
}
