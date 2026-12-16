package com.growkaro.backend.entity;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "verification_task_audit", indexes = {
        @Index(name = "idx_verification_task_audit_task", columnList = "task_id, occurred_at"),
        @Index(name = "idx_verification_task_audit_record", columnList = "task_record_id, occurred_at")
})
@Getter
@Setter
@NoArgsConstructor
public class VerificationTaskAudit {
    @Id
    @Column(nullable = false, updatable = false, length = 36)
    private String id;

    @Column(name = "task_id", nullable = false, updatable = false, length = 36)
    private String taskId;

    @Column(name = "task_record_id", nullable = false, updatable = false, length = 36)
    private String taskRecordId;

    @Column(name = "action_type", nullable = false, updatable = false, length = 30)
    private String actionType;

    @Column(name = "performed_by", nullable = false, updatable = false, length = 36)
    private String performedBy;

    @Column(nullable = false, updatable = false, length = 20)
    private String role;

    @Column(name = "occurred_at", nullable = false, updatable = false)
    private LocalDateTime occurredAt;

    @Column(name = "reason_code", updatable = false, length = 60)
    private String reasonCode;

    @Column(updatable = false, length = 2000)
    private String remarks;

    @Column(name = "previous_value", updatable = false, columnDefinition = "TEXT")
    private String previousValue;

    @Column(name = "updated_value", updatable = false, columnDefinition = "TEXT")
    private String updatedValue;

    @PrePersist
    void onCreate() {
        if (id == null || id.isBlank()) {
            id = "GKTAID" + LocalDateTime.now(ZoneId.of("Asia/Kolkata"))
                    .format(DateTimeFormatter.ofPattern("yyyyMMddHHmmssSSS"));

        }
        if (occurredAt == null) {
            occurredAt = LocalDateTime.now();
        }
    }
}
