package com.growkaro.backend.repository;

import java.util.List;

import org.springframework.stereotype.Repository;

import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;

@Repository 
@RequiredArgsConstructor 
public class SchemeAuditRepository {

    private final EntityManager entityManager;

    private static final String GROUPED_AUDIT_SQL = """
            SELECT
                s.scheme_id,
                s.scheme_name,
                s.scheme_category,
                s.risk_level,
                s.status,
                COUNT(*) AS revision_count
            FROM schemes_aud s
            GROUP BY
                s.scheme_id,
                s.scheme_name,
                s.scheme_category,
                s.risk_level,
                s.status
            ORDER BY
                s.scheme_id ASC,
                s.scheme_name ASC
            LIMIT :limit OFFSET :offset
            """;

    private static final String COUNT_GROUPS_SQL = """
            SELECT COUNT(*) FROM (
                SELECT 1
                FROM schemes_aud s
                GROUP BY
                    s.scheme_id,
                    s.scheme_name,
                    s.scheme_category,
                    s.risk_level,
                    s.status
            ) grouped_schemes
            """;

    public List<Object[]> findGroupedAuditRows(int offset, int limit) {
        return entityManager.createNativeQuery(GROUPED_AUDIT_SQL)
                .setParameter("limit", limit)
                .setParameter("offset", offset)
                .getResultList();
    }

    public long countGroupedAuditRows() {
        Number total = (Number) entityManager.createNativeQuery(COUNT_GROUPS_SQL)
                .getSingleResult();
        return total.longValue();
    }
}