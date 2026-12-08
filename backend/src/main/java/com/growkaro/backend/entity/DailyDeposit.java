package com.growkaro.backend.entity;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Embeddable
@Getter
@Setter
@NoArgsConstructor
public class DailyDeposit {

    public static final BigDecimal MAX_PER_DAY = BigDecimal.valueOf(2000);

    @Column(name = "deposit_id", nullable = false, length = 36)
    private String depositId;

    @Column(name = "deposit_date", nullable = false)
    private LocalDate depositDate;

    @Column(name = "deposit_amount", nullable = false, precision = 19, scale = 2)
    private BigDecimal depositAmount;

    @Column(name = "payment_mode", length = 30)
    private String paymentMode;

    @Column(name = "transaction_reference", length = 100)
    private String transactionReference;

    @Column(name = "proof_url", length = 500)
    private String proofUrl;

    @Column(name = "is_accepted", nullable = false)
    private boolean accepted = true;

    public DailyDeposit(LocalDate depositDate, BigDecimal depositAmount) {
        this(UUID.randomUUID().toString(), depositDate, depositAmount, null, null, null, true);
    }

    public DailyDeposit(
            String depositId,
            LocalDate depositDate,
            BigDecimal depositAmount,
            String paymentMode,
            String transactionReference,
            String proofUrl,
            boolean accepted) {
        this.depositId = depositId == null || depositId.isBlank() ? UUID.randomUUID().toString() : depositId;
        this.depositDate = depositDate;
        this.depositAmount = depositAmount;
        this.paymentMode = paymentMode;
        this.transactionReference = transactionReference;
        this.proofUrl = proofUrl;
        this.accepted = accepted;
    }
}
