package com.duoc.ticketflow.dto;

import com.duoc.ticketflow.model.TicketQueueRecord;
import java.util.List;

public class QueueConsumeResponse {

    private int consumedCount;
    private int failedRoutedToErrorQueueCount;
    private String sourceQueue;
    private String errorQueue;
    private String targetDatabaseTable;
    private List<TicketQueueRecord> savedRecords;
    private List<TicketQueueMessage> errorMessages;

    public int getConsumedCount() { return consumedCount; }
    public void setConsumedCount(int consumedCount) { this.consumedCount = consumedCount; }

    public int getFailedRoutedToErrorQueueCount() { return failedRoutedToErrorQueueCount; }
    public void setFailedRoutedToErrorQueueCount(int failedRoutedToErrorQueueCount) { this.failedRoutedToErrorQueueCount = failedRoutedToErrorQueueCount; }

    public String getSourceQueue() { return sourceQueue; }
    public void setSourceQueue(String sourceQueue) { this.sourceQueue = sourceQueue; }

    public String getErrorQueue() { return errorQueue; }
    public void setErrorQueue(String errorQueue) { this.errorQueue = errorQueue; }

    public String getTargetDatabaseTable() { return targetDatabaseTable; }
    public void setTargetDatabaseTable(String targetDatabaseTable) { this.targetDatabaseTable = targetDatabaseTable; }

    public List<TicketQueueRecord> getSavedRecords() { return savedRecords; }
    public void setSavedRecords(List<TicketQueueRecord> savedRecords) { this.savedRecords = savedRecords; }

    public List<TicketQueueMessage> getErrorMessages() { return errorMessages; }
    public void setErrorMessages(List<TicketQueueMessage> errorMessages) { this.errorMessages = errorMessages; }
}
