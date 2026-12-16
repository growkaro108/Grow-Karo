package com.growkaro.backend.DTO;

import java.time.LocalDate;
import java.time.LocalDateTime;

import com.growkaro.backend.entity.VerificationTask;
import com.growkaro.backend.enums.VerificationRecordStatus;

public record VerificationTaskView(
        String id,
        String category,
        String scopeType,
        String scopeValue,
        String scopeLabel,
        LocalDate depositFromDate,
        LocalDate depositToDate,
        String assigneeId,
        String assigneeName,
        String priority,
        LocalDate dueDate,
        String instructions,
        LocalDateTime createdAt,
        String status,
        long totalRecords,
        long verifiedCount,
        long flaggedCount,
        long pendingCount) {

    public static VerificationTaskView from(VerificationTask task, long total, long verified, long flagged,
            long pending) {
        String status = task.isPaused() ? "PAUSED"
                : flagged > 0 ? "ESCALATED"
                        : pending == total ? "PENDING"
                                : pending > 0 ? "IN_PROGRESS" : "COMPLETED";
        return new VerificationTaskView(
                task.getId(),
                task.getCategory().name(),
                task.getScopeType().name(),
                task.getScopeValue(),
                task.getScopeLabel(),
                task.getDepositFromDate(),
                task.getDepositToDate(),
                task.getAssignee().getId(),
                task.getAssignee().getName(),
                task.getPriority(),
                task.getDueDate(),
                task.getInstructions(),
                task.getCreatedAt(),
                status,
                total,
                verified,
                flagged,
                pending);
    }
}
