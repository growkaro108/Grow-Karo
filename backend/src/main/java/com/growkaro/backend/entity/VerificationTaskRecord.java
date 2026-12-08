package com.growkaro.backend.entity;

import java.time.LocalDateTime;

import com.growkaro.backend.enums.VerificationRecordStatus;
import com.growkaro.backend.enums.VerificationRecordType;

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
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.persistence.Version;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "verification_task_records", indexes = {
        @Index(name = "idx_verification_task_records_task_state", columnList = "task_id, state"),
        @Index(name = "idx_verification_task_records_source", columnList = "source_type, source_record_id")
}, uniqueConstraints = @UniqueConstraint(
        name = "uq_verification_task_source",
        columnNames = { "task_id", "source_type", "source_record_id" }))
@Getter
@Setter
@NoArgsConstructor
public class VerificationTaskRecord {
    @Id
    @Column(nullable = false, updatable = false, length = 36)
    private String id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "task_id", nullable = false)
    private VerificationTask task;

    @Enumerated(EnumType.STRING)
    @Column(name = "source_type", nullable = false, length = 20)
    private VerificationRecordType sourceType;

    @Column(name = "source_record_id", nullable = false, length = 100)
    private String sourceRecordId;

    @Column(name = "source_parent_id", nullable = false, length = 100)
    private String sourceParentId;

    @Column(name = "snapshot_scheme_id", nullable = false, length = 100)
    private String snapshotSchemeId;

    @Column(name = "snapshot_scheme_name", nullable = false, length = 255)
    private String snapshotSchemeName;

    @Column(name = "snapshot_category", nullable = false, length = 100)
    private String snapshotCategory;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private VerificationRecordStatus state = VerificationRecordStatus.UNVERIFIED;

    @Column(name = "reason_code", length = 60)
    private String reasonCode;

    @Column(length = 2000)
    private String remarks;

    @Column(name = "resolution_remarks", length = 2000)
    private String resolutionRemarks;

    @Column(name = "proof_url", length = 500)
    private String proofUrl;

    @Column(name = "updated_by", length = 36)
    private String updatedBy;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @Version
    private Long version;

    @PrePersist
    void onCreate() {
        if (id == null || id.isBlank()) {
            id = java.util.UUID.randomUUID().toString();
        }
        LocalDateTime now = LocalDateTime.now();
        createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
