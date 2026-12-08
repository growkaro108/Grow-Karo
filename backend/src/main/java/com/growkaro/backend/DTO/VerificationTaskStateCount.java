package com.growkaro.backend.DTO;

import com.growkaro.backend.enums.VerificationRecordStatus;

public record VerificationTaskStateCount(
        String taskId,
        VerificationRecordStatus state,
        long count) {
}
