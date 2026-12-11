package com.growkaro.backend.repository;

import com.growkaro.backend.entity.User;
import com.growkaro.backend.entity.User.Role;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public interface UserRepository extends JpaRepository<User, String> {

        // get all user email
        @Query("SELECT u.email FROM User u")
        List<String> findAllEmail();

        List<User> findAllByEmailIn(Set<String> adminEmails);

        // get all user email whose schemeAlerts is true
        @Query("SELECT u.email FROM User u WHERE u.schemeAlerts = true")
        List<String> findEmailOfUsersWantSchemeAlerts();

        // find by id with nominee and guardian
        @Query("SELECT u FROM User u LEFT JOIN FETCH u.nominees un LEFT JOIN FETCH u.guardian ug WHERE u.id = :userId")
        Optional<User> findByIdWithNomineeAndGuardian(@Param("userId") String userId);

        // get all user phone no.
        @Query("SELECT u.phone FROM User u")
        List<String> findAllPhoneNo();
        // ── Search ───────────────────────────────────────────────────────────────

        @Query("SELECT u FROM User u WHERE " +
                        "LOWER(u.name) LIKE LOWER(CONCAT('%', :query, '%')) OR " +
                        "LOWER(u.email) LIKE LOWER(CONCAT('%', :query, '%')) OR " +
                        "LOWER(u.id) LIKE LOWER(CONCAT('%', :query, '%'))")
        Page<User> searchUsers(@Param("query") String query, Pageable pageable);

        @Query(value = """
                        SELECT DISTINCT u FROM User u
                        LEFT JOIN FETCH u.enrolledSchemes es
                        LEFT JOIN FETCH es.scheme
                        WHERE u.role = :role
                          AND (
                               :query IS NULL OR :query = '' OR
                               LOWER(u.name) LIKE LOWER(CONCAT('%', :query, '%')) OR
                               LOWER(u.email) LIKE LOWER(CONCAT('%', :query, '%')) OR
                               LOWER(u.id) LIKE LOWER(CONCAT('%', :query, '%'))
                          )
                          AND (
                               :schemeFilter IS NULL OR :schemeFilter = '' OR LOWER(:schemeFilter) = 'all' OR
                               EXISTS (
                                   SELECT sub.userSchemeId FROM UserScheme sub
                                   WHERE sub.user = u
                                     AND LOWER(sub.scheme.schemeId) = LOWER(:schemeFilter)
                               )
                          )
                        """, countQuery = """
                        SELECT COUNT(DISTINCT u) FROM User u
                        WHERE u.role = :role
                          AND (
                               :query IS NULL OR :query = '' OR
                               LOWER(u.name) LIKE LOWER(CONCAT('%', :query, '%')) OR
                               LOWER(u.email) LIKE LOWER(CONCAT('%', :query, '%')) OR
                               LOWER(u.id) LIKE LOWER(CONCAT('%', :query, '%'))
                          )
                          AND (
                               :schemeFilter IS NULL OR :schemeFilter = '' OR LOWER(:schemeFilter) = 'all' OR
                               EXISTS (
                                   SELECT sub.userSchemeId FROM UserScheme sub
                                   WHERE sub.user = u
                                     AND LOWER(sub.scheme.schemeId) = LOWER(:schemeFilter)
                               )
                          )
                        """)
        Page<User> findByQueryAndRole(
                        @Param("query") String query,
                        @Param("schemeFilter") String schemeFilter,
                        @Param("role") Role role,
                        Pageable pageable);

        // fetch who have at least one userscheme
        @Query("SELECT DISTINCT u FROM User u JOIN FETCH u.enrolledSchemes us JOIN FETCH us.scheme s")
        Page<User> findWithUserScheme(Pageable pageable);

        // get all user who joined scheme or not
        @Query("SELECT DISTINCT u FROM User u LEFT JOIN FETCH u.enrolledSchemes us LEFT JOIN FETCH us.scheme s")
        Page<User> findAllWithUserScheme(Pageable pageable);

        @Query("SELECT u FROM User u LEFT JOIN FETCH u.guardian ug LEFT JOIN FETCH u.bankDetails bkd WHERE u.id = :userId")
        User findUserFullDetails(@Param("userId") String userId);

        // ── Lookup ───────────────────────────────────────────────────────────────
        Optional<User> findByEmail(String email);

        Optional<User> findByPhone(String phone);

        Optional<User> findByEmailOrPhone(String email, String phone);

        // ── Existence checks ─────────────────────────────────────────────────────

        boolean existsByEmail(String email);

        boolean existsByPhone(String phone);

        boolean existsByPhoneAndIdNot(String phone, String id);

        // ── Role-based queries ───────────────────────────────────────────────────

        List<User> findByRole(User.Role role);

        Page<User> findByRole(User.Role role, Pageable pageable);

        long countByRole(User.Role role);

        // ── Status filters ───────────────────────────────────────────────────────

        Page<User> findByActive(boolean active, Pageable pageable);

        List<User> findByActiveAndRole(boolean active, User.Role role);

        // ── Date range ───────────────────────────────────────────────────────────

        List<User> findByCreatedAtBetween(LocalDateTime from, LocalDateTime to);

        long countByCreatedAtBetween(LocalDateTime from, LocalDateTime to);

        // ── Dashboard stats ──────────────────────────────────────────────────────

        long countByActive(boolean active);

        long countByEmailVerified(boolean verified);
}
