package com.growkaro.backend.DTO;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import com.growkaro.backend.enums.UserSchemeStatus;

public record VerificationTaskRecordSource(
        String recordId,
        String userId,
        String userName,
        String email,
        String phone,
        LocalDateTime enrollmentDate,
        UserSchemeStatus enrollmentStatus,
        BigDecimal depositAmount,
        String paymentMode,
        String transactionReference,
        LocalDate depositDate,
        String paymentProofUrl,
        Boolean accepted) {
}
