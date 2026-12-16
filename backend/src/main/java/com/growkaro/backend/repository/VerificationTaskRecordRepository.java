package com.growkaro.backend.repository;

import java.util.List;
import java.util.Optional;
import java.util.Collection;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.growkaro.backend.entity.VerificationTaskRecord;
import com.growkaro.backend.DTO.VerificationTaskRecordSource;
import com.growkaro.backend.DTO.VerificationTaskStateCount;
import com.growkaro.backend.enums.VerificationRecordStatus;
import com.growkaro.backend.enums.VerificationRecordType;

import jakarta.persistence.LockModeType;

public interface VerificationTaskRecordRepository extends JpaRepository<VerificationTaskRecord, String> {
        List<VerificationTaskRecord> findByTask_IdOrderByCreatedAtAsc(String taskId);

        @Query(value = """
                        SELECT DISTINCT r
                        FROM VerificationTaskRecord r
                        LEFT JOIN UserScheme us ON us.userSchemeId = r.sourceParentId
                        LEFT JOIN us.user u
                        LEFT JOIN us.dailyDepositLedger deposit ON deposit.depositId = r.sourceRecordId
                        WHERE r.task.id = :taskId
                                AND (:state IS NULL OR r.state = :state
                                        OR (:includeReverify = true AND r.state = com.growkaro.backend.enums.VerificationRecordStatus.REVERIFY))
                                AND (:search = ''
                                        OR LOWER(COALESCE(u.name, '')) LIKE LOWER(CONCAT('%', :search, '%'))
                                        OR LOWER(COALESCE(u.email, '')) LIKE LOWER(CONCAT('%', :search, '%'))
                                        OR LOWER(COALESCE(u.phone, '')) LIKE LOWER(CONCAT('%', :search, '%'))
                                        OR LOWER(r.snapshotSchemeName) LIKE LOWER(CONCAT('%', :search, '%'))
                                        OR LOWER(r.snapshotCategory) LIKE LOWER(CONCAT('%', :search, '%'))
                                        OR LOWER(r.sourceRecordId) LIKE LOWER(CONCAT('%', :search, '%'))
                                        OR LOWER(COALESCE(deposit.transactionReference, '')) LIKE LOWER(CONCAT('%', :search, '%')))
                        """, countQuery = """
                        SELECT COUNT(DISTINCT r.id)
                        FROM VerificationTaskRecord r
                        LEFT JOIN UserScheme us ON us.userSchemeId = r.sourceParentId
                        LEFT JOIN us.user u
                        LEFT JOIN us.dailyDepositLedger deposit ON deposit.depositId = r.sourceRecordId
                        WHERE r.task.id = :taskId
                                AND (:state IS NULL OR r.state = :state
                                        OR (:includeReverify = true AND r.state = com.growkaro.backend.enums.VerificationRecordStatus.REVERIFY))
                                AND (:search = ''
                                        OR LOWER(COALESCE(u.name, '')) LIKE LOWER(CONCAT('%', :search, '%'))
                                        OR LOWER(COALESCE(u.email, '')) LIKE LOWER(CONCAT('%', :search, '%'))
                                        OR LOWER(COALESCE(u.phone, '')) LIKE LOWER(CONCAT('%', :search, '%'))
                                        OR LOWER(r.snapshotSchemeName) LIKE LOWER(CONCAT('%', :search, '%'))
                                        OR LOWER(r.snapshotCategory) LIKE LOWER(CONCAT('%', :search, '%'))
                                        OR LOWER(r.sourceRecordId) LIKE LOWER(CONCAT('%', :search, '%'))
                                        OR LOWER(COALESCE(deposit.transactionReference, '')) LIKE LOWER(CONCAT('%', :search, '%')))
                        """)
        Page<VerificationTaskRecord> searchTaskRecords(
                        @Param("taskId") String taskId,
                        @Param("search") String search,
                        @Param("state") VerificationRecordStatus state,
                        @Param("includeReverify") boolean includeReverify,
                        Pageable pageable);

        Optional<VerificationTaskRecord> findByIdAndTask_Id(String id, String taskId);

        @Query("""
                        SELECT new com.growkaro.backend.DTO.VerificationTaskRecordSource(
                                r.id,
                                u.id,
                                u.name,
                                u.email,
                                u.phone,
                                us.enrollmentDate,
                                us.status,
                                COALESCE(deposit.depositAmount, us.paidAmount, 0),
                                deposit.paymentMode,
                                deposit.transactionReference,
                                deposit.depositDate,
                                deposit.proofUrl,
                                deposit.accepted)
                        FROM VerificationTaskRecord r
                        JOIN UserScheme us ON us.userSchemeId = r.sourceParentId
                        JOIN us.user u
                        LEFT JOIN us.dailyDepositLedger deposit ON deposit.depositId = r.sourceRecordId
                        WHERE r.id IN :recordIds
                        """)
        List<VerificationTaskRecordSource> findTaskRecordSources(@Param("recordIds") List<String> recordIds);

        List<VerificationTaskRecord> findByTask_IdInOrderByCreatedAtAsc(List<String> taskIds);

        @Query("""
                        SELECT new com.growkaro.backend.DTO.VerificationTaskStateCount(
                            r.task.id, r.state, COUNT(r))
                        FROM VerificationTaskRecord r
                        WHERE r.task.id IN :taskIds
                        GROUP BY r.task.id, r.state
                        """)
        List<VerificationTaskStateCount> countByTaskIds(@Param("taskIds") List<String> taskIds);

        @Lock(LockModeType.PESSIMISTIC_WRITE)
        @Query("SELECT r FROM VerificationTaskRecord r JOIN FETCH r.task t JOIN FETCH t.assignee WHERE r.id = :recordId AND t.id = :taskId")
        Optional<VerificationTaskRecord> findForUpdate(
                        @Param("taskId") String taskId,
                        @Param("recordId") String recordId);

        long countByTask_Id(String taskId);

        long countByTask_IdAndState(String taskId, com.growkaro.backend.enums.VerificationRecordStatus state);

        boolean existsByTask_IdAndStateIn(
                        String taskId, Collection<VerificationRecordStatus> states);

        boolean existsByTask_IdAndSourceTypeAndSourceRecordId(
                        String taskId, VerificationRecordType sourceType, String sourceRecordId);
}
