package com.growkaro.backend.DTO;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record VerificationTaskRecordView(
        String id,
        String recordType,
        String sourceRecordId,
        String state,
        String userId,
        String userName,
        String email,
        String phone,
        String schemeId,
        String schemeName,
        String schemeCategory,
        LocalDateTime enrollmentDate,
        BigDecimal amount,
        String paymentMode,
        String transactionReference,
        LocalDateTime timestamp,
        String proofUrl,
        String discrepancyProofUrl,
        String sourceStatus,
        String reasonCode,
        String remarks,
        String resolutionRemarks) {
}
