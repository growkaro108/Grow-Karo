package com.growkaro.backend.entity;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

import com.growkaro.backend.enums.VerificationTaskCategory;
import com.growkaro.backend.enums.VerificationTaskScopeType;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "verification_tasks", indexes = {
        @Index(name = "idx_verification_tasks_assignee", columnList = "assignee_id, created_at"),
        @Index(name = "idx_verification_tasks_scope", columnList = "scope_type, scope_value")
})
@Getter
@Setter
@NoArgsConstructor
public class VerificationTask {
    @Id
    @Column(nullable = false, updatable = false, length = 36)
    private String id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 50)
    private VerificationTaskCategory category;

    @Enumerated(EnumType.STRING)
    @Column(name = "scope_type", nullable = false, length = 20)
    private VerificationTaskScopeType scopeType;

    @Column(name = "scope_value", nullable = false, length = 100)
    private String scopeValue;

    @Column(name = "scope_label", nullable = false, length = 255)
    private String scopeLabel;

    @Column(name = "deposit_from_date")
    private LocalDate depositFromDate;

    @Column(name = "deposit_to_date")
    private LocalDate depositToDate;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "assignee_id", nullable = false)
    private Employee assignee;

    @Column(nullable = false, length = 20)
    private String priority;

    @Column(name = "due_date", nullable = false)
    private LocalDate dueDate;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String instructions;

    @Column(name = "created_by", nullable = false, length = 36, updatable = false)
    private String createdBy;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "is_paused", nullable = false)
    private boolean paused;

    @PrePersist
    void onCreate() {
        if (id == null || id.isBlank()) {
            id  = "GKTID"+ LocalDateTime.now(ZoneId.of("Asia/Kolkata")).format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
        }
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }
}
