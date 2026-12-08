package com.growkaro.backend.repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.growkaro.backend.DTO.DailyDepositTaskCandidate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import com.growkaro.backend.DTO.UserPortfolio;
import com.growkaro.backend.entity.Scheme;
import com.growkaro.backend.entity.User;
import com.growkaro.backend.entity.UserScheme;
import com.growkaro.backend.enums.UserSchemeStatus;

import jakarta.persistence.LockModeType;

public interface UserSchemeRepository extends JpaRepository<UserScheme, String> {

        @Query("""
                        SELECT new com.growkaro.backend.DTO.DailyDepositTaskCandidate(
                                us.userSchemeId, deposit.depositId, scheme)
                        FROM UserScheme us
                        JOIN us.dailyDepositLedger deposit
                        JOIN us.scheme scheme
                        WHERE scheme.schemeId = :schemeId
                                AND LOWER(scheme.planType) = 'daily_deposit'
                                AND deposit.accepted = true
                                AND deposit.depositDate BETWEEN :fromDate AND :toDate
                        """)
        List<DailyDepositTaskCandidate> findTaskDepositsByScheme(
                        @Param("schemeId") String schemeId,
                        @Param("fromDate") LocalDate fromDate,
                        @Param("toDate") LocalDate toDate);

        @Query("""
                        SELECT new com.growkaro.backend.DTO.DailyDepositTaskCandidate(
                                us.userSchemeId, deposit.depositId, scheme)
                        FROM UserScheme us
                        JOIN us.dailyDepositLedger deposit
                        JOIN us.scheme scheme
                        WHERE scheme.schemeCategory = :category
                                AND LOWER(scheme.planType) = 'daily_deposit'
                                AND deposit.accepted = true
                                AND deposit.depositDate BETWEEN :fromDate AND :toDate
                        """)
        List<DailyDepositTaskCandidate> findTaskDepositsByCategory(
                        @Param("category") String category,
                        @Param("fromDate") LocalDate fromDate,
                        @Param("toDate") LocalDate toDate);

        @Query("SELECT us FROM UserScheme us JOIN FETCH us.user u JOIN FETCH us.scheme s WHERE s.schemeId = :schemeId")
        List<UserScheme> findTaskEnrollmentsByScheme(@Param("schemeId") String schemeId);

        @Query("SELECT us FROM UserScheme us JOIN FETCH us.user u JOIN FETCH us.scheme s WHERE s.schemeCategory = :category")
        List<UserScheme> findTaskEnrollmentsByCategory(@Param("category") String category);

        @Query("SELECT us FROM UserScheme us JOIN FETCH us.user u JOIN FETCH us.scheme s WHERE us.userSchemeId IN :ids")
        List<UserScheme> findTaskEnrollmentsByIds(@Param("ids") List<String> ids);

        @Query(value = """
                        SELECT us
                        FROM UserScheme us
                        WHERE (:status = 'all'
                                OR (:status = 'pending' AND us.isApproved = false)
                                OR (:status = 'approved' AND us.isApproved = true
                                        AND us.bondImageURL IS NOT NULL AND us.bondImageURL <> '')
                                OR (:status = 'notApproved'
                                        AND (us.bondImageURL IS NULL OR us.bondImageURL = '')))
                                AND (:query = ''
                                        OR LOWER(us.user.name) LIKE LOWER(CONCAT('%', :query, '%'))
                                        OR LOWER(us.scheme.schemeName) LIKE LOWER(CONCAT('%', :query, '%')))
                        ORDER BY CASE WHEN us.bondImageURL IS NULL OR us.bondImageURL = '' THEN 0 ELSE 1 END,
                                us.requestDate DESC
                        """,
                        countQuery = """
                                        SELECT COUNT(us)
                                        FROM UserScheme us
                                        WHERE (:status = 'all'
                                                OR (:status = 'pending' AND us.isApproved = false)
                                                OR (:status = 'approved' AND us.isApproved = true
                                                        AND us.bondImageURL IS NOT NULL AND us.bondImageURL <> '')
                                                OR (:status = 'notApproved'
                                                        AND (us.bondImageURL IS NULL OR us.bondImageURL = '')))
                                                AND (:query = ''
                                                        OR LOWER(us.user.name) LIKE LOWER(CONCAT('%', :query, '%'))
                                                        OR LOWER(us.scheme.schemeName) LIKE LOWER(CONCAT('%', :query, '%')))
                                        """)
        Page<UserScheme> findEnrollmentRequests(
                        @Param("status") String status,
                        @Param("query") String query,
                        Pageable pageable);

        @Query("SELECT COUNT(us) FROM UserScheme us WHERE us.isApproved = false")
        long countPendingEnrollmentRequests();

        @Query("""
                        SELECT COUNT(us) FROM UserScheme us
                        WHERE us.isApproved = true
                                AND us.bondImageURL IS NOT NULL AND us.bondImageURL <> ''
                        """)
        long countApprovedEnrollmentRequests();

        @Query("""
                        SELECT COUNT(us) FROM UserScheme us
                        WHERE us.bondImageURL IS NULL OR us.bondImageURL = ''
                        """)
        long countEnrollmentRequestsWithoutBond();

        @Query("SELECT us FROM UserScheme us JOIN FETCH us.scheme AND JOIN FETCH us.user WHERE us.userSchemeId = :userSchemeId")
        Optional<UserScheme> findByUserSchemeId(@Param("userSchemeId") String userSchemeId);

        @Query("SELECT us FROM UserScheme us JOIN FETCH us.scheme WHERE us.user.id = :userId")
        List<UserScheme> findAllByUserId(@Param("userId") String userId);

        Optional<UserScheme> findBySchemeAndUser(Scheme scheme, User user);

        @Query("SELECT us.scheme.schemeId FROM UserScheme us WHERE us.user = :user")
        List<String> findAllJoinedSchemeId(@Param("user") User user);

        @Query("SELECT us FROM UserScheme us WHERE us.user.id = :userId")
        List<UserScheme> findByUser_UserId(@Param("userId") String userId);

        List<UserPortfolio> findByUserId(String userId);

        boolean existsByNomineeNomineeId(String nomineeId);

        @Lock(LockModeType.PESSIMISTIC_WRITE)
        @Query("SELECT us FROM UserScheme us JOIN FETCH us.scheme AND JOIN FETCH us.user WHERE us.maturityDate < :today AND us.status = 'MATURED' AND us.reinvestedIntoUserSchemeId IS NULL")
        List<UserScheme> findAllByMaturityDatePassedAndNotReInvestedYet(@Param("today") LocalDate today);

        @Lock(LockModeType.PESSIMISTIC_WRITE)
        @Query("SELECT us FROM UserScheme us JOIN FETCH us.user WHERE us.userSchemeId = :userSchemeId")
        Optional<UserScheme> findByUserSchemeIdWithUser(@Param("userSchemeId") String userSchemeId);

        @Query("SELECT us FROM UserScheme us JOIN FETCH us.user u JOIN FETCH us.scheme s WHERE " +
                        "(LOWER(u.name) LIKE LOWER(CONCAT('%', :query, '%')) OR " +
                        "LOWER(s.schemeName) LIKE LOWER(CONCAT('%', :query, '%')) OR " +
                        "LOWER(us.bondNumber) LIKE LOWER(CONCAT('%', :query, '%'))) " +
                        "AND us.maturityDate <= :maturityCutoff " +
                        "AND us.status IN :statuses")
        Page<UserScheme> findNearMaturityOrOverdueUsers(
                        @Param("query") String query,
                        @Param("maturityCutoff") LocalDate maturityCutoff,
                        @Param("statuses") List<UserSchemeStatus> statuses,
                        Pageable pageable);

        @Query("SELECT us FROM UserScheme us JOIN FETCH us.user u JOIN FETCH u.bankDetails bd JOIN FETCH us.scheme s WHERE us.maturityDate <= :cutoff AND us.status NOT IN :statuses")
        List<UserScheme> debugDateStatus(@Param("cutoff") LocalDate cutoff,
                        @Param("statuses") List<UserSchemeStatus> statuses);

        @Lock(LockModeType.PESSIMISTIC_WRITE)
        @Query("SELECT us FROM UserScheme us JOIN FETCH us.scheme JOIN FETCH us.user WHERE us.userSchemeId = :userSchemeId")
        Optional<UserScheme> findByUserSchemeIdForUpdate(@Param("userSchemeId") String userSchemeId);

        // get all approved user
        @Query("""
                        SELECT us
                        FROM UserScheme
                        us JOIN
                        FETCH us.scheme
                        WHERE us.isApproved=true
                        AND us.nextPayoutDate=:today
                        AND us.status NOT IN ('SETTLEMENT_PENDING', 'SETTLED', 'REINVESTED', 'WITHDRAWN', 'REJECTED')""")

        List<UserScheme> findAllApprovedUserSchemes(@Param("today") LocalDate today);

        // find all user scheme whose maturity date is in range of 10 to 15 days
        @Lock(LockModeType.PESSIMISTIC_WRITE)
        @Query("SELECT DISTINCT us FROM UserScheme us JOIN FETCH us.user JOIN FETCH us.scheme WHERE us.maturityDate BETWEEN :today AND :endDate")
        List<UserScheme> findAllByMaturityDate(@Param("today") LocalDate today, @Param("endDate") LocalDate endDate);
        // ── Overview dashboard queries ────────────────────────────────────────────

        /** Total AUM: sum of paidAmount across all approved UserSchemes. */
        @Query("SELECT COALESCE(SUM(us.paidAmount), 0) FROM UserScheme us WHERE us.isApproved = true")
        BigDecimal findTotalAUM();

        /** Number of distinct investors with at least one approved scheme. */
        @Query("SELECT COUNT(DISTINCT us.user.id) FROM UserScheme us WHERE us.isApproved = true")
        long countActiveInvestors();

        /** Per-scheme AUM breakdown: [{schemeName, aum}] */
        @Query("""
                        SELECT us.scheme.schemeName AS schemeName,
                               COALESCE(SUM(us.paidAmount), 0) AS aum
                        FROM UserScheme us
                        WHERE us.isApproved = true
                        GROUP BY us.scheme.schemeName
                        """)
        List<Map<String, Object>> findSchemeAumBreakdown();

        // Aggregate in the database so the graph only transfers one value per month.
        @Query("""
                        SELECT new com.growkaro.backend.repository.MonthlyInvestmentTotal(
                               MONTH(us.requestDate), SUM(us.paidAmount))
                        FROM UserScheme us
                        WHERE us.isApproved = true
                              AND us.requestDate >= :startDate
                              AND us.requestDate < :endDate
                        GROUP BY MONTH(us.requestDate)
                        ORDER BY MONTH(us.requestDate)
                        """)
        List<MonthlyInvestmentTotal> findMonthlyInvestmentData(
                        @Param("startDate") LocalDateTime startDate,
                        @Param("endDate") LocalDateTime endDate);
}