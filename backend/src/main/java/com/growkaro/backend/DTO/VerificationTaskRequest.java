package com.growkaro.backend.DTO;

import java.time.LocalDate;

import com.growkaro.backend.enums.VerificationTaskCategory;
import com.growkaro.backend.enums.VerificationTaskScopeType;

public record VerificationTaskRequest(
        VerificationTaskCategory category,
        VerificationTaskScopeType scopeType,
        String scopeValue,
        String assigneeId,
        String priority,
        LocalDate dueDate,
        String instructions,
        LocalDate depositFromDate,
        LocalDate depositToDate) {
}
