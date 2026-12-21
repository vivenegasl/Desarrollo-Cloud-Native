package com.duoc.ticketflow.repository;

import com.duoc.ticketflow.model.TicketQueueRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface TicketQueueRecordRepository extends JpaRepository<TicketQueueRecord, Long> {
    List<TicketQueueRecord> findByEventCodeOrderByConsumedAtDesc(String eventCode);
    List<TicketQueueRecord> findByProcessingStatusOrderByConsumedAtDesc(String processingStatus);
    boolean existsByMessageId(String messageId);
}
