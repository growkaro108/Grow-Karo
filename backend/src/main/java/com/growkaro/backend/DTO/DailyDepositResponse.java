package com.growkaro.backend.DTO;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.growkaro.backend.entity.DailyDeposit;

public record DailyDepositResponse(
        Integer depositNumber,
        String depositId,
        LocalDate depositDate,
        BigDecimal depositAmount,
        String paymentMode,
        String transactionReference,
        String proofUrl,
        boolean accepted) {

    public static DailyDepositResponse fromEntity(DailyDeposit deposit, int index) {
        return new DailyDepositResponse(
                index + 1,
                deposit.getDepositId(),
                deposit.getDepositDate(),
                deposit.getDepositAmount(),
                deposit.getPaymentMode(),
                deposit.getTransactionReference(),
                deposit.getProofUrl(),
                deposit.isAccepted());
    }
}
