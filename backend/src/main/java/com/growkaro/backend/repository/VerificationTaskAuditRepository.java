package com.growkaro.backend.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.growkaro.backend.entity.VerificationTaskAudit;

public interface VerificationTaskAuditRepository extends JpaRepository<VerificationTaskAudit, String> {
}
