package com.growkaro.backend.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.growkaro.backend.entity.VerificationTask;
import com.growkaro.backend.enums.VerificationTaskCategory;

public interface VerificationTaskRepository extends JpaRepository<VerificationTask, String> {
    List<VerificationTask> findAllByOrderByCreatedAtDesc();

    List<VerificationTask> findByAssignee_IdOrderByCreatedAtDesc(String employeeId);

    List<VerificationTask> findByCategory(VerificationTaskCategory category);
}
