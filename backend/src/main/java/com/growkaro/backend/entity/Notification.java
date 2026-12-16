package com.growkaro.backend.entity;

import jakarta.persistence.*;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import org.hibernate.envers.Audited;

@Getter
@Setter
@ToString
@NoArgsConstructor
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
@Entity
@Table(name = "notifications", indexes = {
        @Index(name = "idx_notifications_receiver_read", columnList = "receiverId, receiverType, is_read"),
        @Index(name = "idx_notifications_created_at", columnList = "createdAt")
})
@Audited
public class Notification {

    @Id
    @EqualsAndHashCode.Include
    private String id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ReceiverType receiverType;

    @Column(nullable = false)
    private String receiverId;

    @Column(nullable = false, length = 255)
    private String title;

    @Column(nullable = false, length = 1000)
    private String message;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private NotificationType notificationType = NotificationType.INFO;

    @Enumerated(EnumType.STRING)
    @Column(length = 40)
    private ActionType actionType;

    @Column(name = "is_read", nullable = false)
    private boolean read = false;

    @Column(length = 500)
    private String actionUrl;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(nullable = false)
    private LocalDateTime updatedAt;

    public enum NotificationType {
        INFO, SUCCESS, WARNING, PAYMENT, SYSTEM, LIMIT_UPDATED
    }

    public enum ReceiverType {
        Remitter, User, Admin, Employee
    }

    public enum ActionType {
        FUND_TRANSFER_INITIATED,
        FUND_TRANSFER_COMPLETED,
        PAYMENT_FAILED,
        WITHDRAWAL_REQUESTED,
        WITHDRAWAL_APPROVED,
        WITHDRAWAL_REJECTED,
        WITHDRAWAL_DISBURSED,
        INVESTMENT_CONFIRMED,
        PROFIT_CREDITED,
        SCHEME_MATURITY_REMINDER,
        SCHEME_MATURED,
        SCHEME_REINVESTED,
        KYC_SUBMITTED,
        KYC_APPROVED,
        KYC_REJECTED,
        BANK_DETAILS_UPDATED,
        REMITTER_ONBOARDED,
        ALLOCATION_LIMIT_UPDATED,
        LOW_ALLOCATION_BALANCE,
        SETTLEMENT_SUBMITTED,
        LOGIN,
        PASSWORD_CHANGED,
        SYSTEM_ALERT,
        ISSUE_REPLIED,
        ISSUE_RESOLVED,
        TASK_ASSIGNED,
        TASK_FLAGGED,
        TASK_RESOLVED,
        TASK_RECORDS_ADDED,
        INFO
    }

    @PrePersist
    private void onCreate() {
        LocalDateTime indianTimezone = LocalDateTime.now(ZoneId.of("Asia/Kolkata"));
        if (this.id == null) {
            String timestampPart = indianTimezone.format(DateTimeFormatter.ofPattern("yyyyMMddHHmmssSSS"));
            // String randomPart = UUID.randomUUID().toString().replace("-",
            // "").substring(0, 6).toUpperCase();
            this.id = "GKNID-" + timestampPart;
        }
        if (this.createdAt == null) {
            this.createdAt = indianTimezone;
        }
        if (this.updatedAt == null) {
            this.updatedAt = indianTimezone;
        }
    }

    @PreUpdate
    private void onUpdate() {
        this.updatedAt = LocalDateTime.now(ZoneId.of("Asia/Kolkata"));
    }

    public Notification(String id, ReceiverType receiverType, String receiverId, String title, String message,
            NotificationType notificationType, ActionType actionType, boolean read, String actionUrl,
            LocalDateTime createdAt, LocalDateTime updatedAt) {
        this.id = id;
        this.receiverType = receiverType;
        this.receiverId = receiverId;
        this.title = title;
        this.message = message;
        this.notificationType = notificationType;
        this.actionType = actionType;
        this.read = read;
        this.actionUrl = actionUrl;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

}