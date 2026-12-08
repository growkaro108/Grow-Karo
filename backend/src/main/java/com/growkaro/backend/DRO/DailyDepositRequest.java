package com.growkaro.backend.DRO;

import java.math.BigDecimal;
import java.time.LocalDate;

public record DailyDepositRequest(
        String depositId,
        LocalDate depositDate,
        BigDecimal depositAmount,
        String paymentMode,
        String transactionReference,
        String proofUrl) {

    public DailyDepositRequest(LocalDate depositDate, BigDecimal depositAmount) {
        this(null, depositDate, depositAmount, null, null, null);
    }
}
