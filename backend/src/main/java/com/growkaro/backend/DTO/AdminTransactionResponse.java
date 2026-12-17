package com.growkaro.backend.DTO;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Comparator;

import com.growkaro.backend.entity.Transaction;
import com.growkaro.backend.entity.UserSchemeReedemLedger;
import com.growkaro.backend.entity.UserSchemeReedemLedger.ReedeemStatus;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AdminTransactionResponse {

    private String id;
    private String userName;
    private String userEmail;
    private BigDecimal amount;
    private String method; // derived from bankDetails / UPI etc.
    private String status; // "pending" | "approved" | "rejected"
    private LocalDateTime requestedAt;
    private String paymentMode;
    private String settlementType;
    private String transactionReference;
    private String paymentRecipient;
    private String proofUrl;
    private LocalDateTime settlementDate;
    private String settlementRemarks;
    private String schemeName;
    private String requestType;
    private String redemptionType;
    private String redemptionStatus;
    private NearMaturityUserSchemeResponse maturityScheme;

    public static AdminTransactionResponse fromEntity(Transaction txn) {
        ReedeemStatus expectedRedemptionStatus = switch (txn.getStatus()) {
            case PENDING -> ReedeemStatus.REQUESTED;
            case PROCESSED -> ReedeemStatus.IN_PROGRESS;
            case SUCCESS -> ReedeemStatus.COMPLETED;
            case FAILED, REJECTED, REFUNDED -> ReedeemStatus.REJECTED;
        };
        UserSchemeReedemLedger redemption = txn.getUserScheme() == null
                || txn.getUserScheme().getReedemLedger() == null
                        ? null
                        : txn.getUserScheme().getReedemLedger().stream()
                                .filter(ledger -> ledger.getStatus() == expectedRedemptionStatus
                                        && ledger.getRedeemAmount() != null
                                        && txn.getAmount() != null
                                        && ledger.getRedeemAmount().compareTo(txn.getAmount()) == 0)
                                .max(Comparator.comparing(UserSchemeReedemLedger::getId,
                                        Comparator.nullsFirst(Long::compareTo)))
                                .orElse(null);

        return AdminTransactionResponse.builder()
                .id(txn.getId())
                .userName(txn.getUser().getName())
                .userEmail(txn.getUser().getEmail())
                .amount(txn.getAmount())
                .method(txn.getBankDetails() != null
                        ? txn.getBankDetails().getBankName()
                        : "N/A")
                .status(mapStatus(txn.getStatus()))
                .requestedAt(txn.getCreatedAt())
                .paymentMode(txn.getPaymentMode())
                .settlementType(txn.getSettlementType())
                .transactionReference(txn.getTransactionReference())
                .paymentRecipient(txn.getPaymentRecipient())
                .proofUrl(txn.getProofUrl())
                .settlementDate(txn.getSettlementDate())
                .settlementRemarks(txn.getSettlementRemarks())
                .schemeName(txn.getSchemeName())
                .requestType(txn.getType() == null ? null : txn.getType().name())
                .redemptionType(redemption == null || redemption.getRedeemType() == null
                        ? null
                        : redemption.getRedeemType().name())
                .redemptionStatus(redemption == null || redemption.getStatus() == null
                        ? null
                        : redemption.getStatus().name().toLowerCase())
                .maturityScheme(txn.getUserScheme() == null
                        || txn.getStatus() != Transaction.TransactionStatus.PENDING
                        || (txn.getType() != Transaction.TransactionType.AGGRESSIVE_WITHDRAWAL
                                && txn.getType() != Transaction.TransactionType.MATURITY_WITHDRAWAL)
                        ? null
                        : NearMaturityUserSchemeResponse.fromUserScheme(txn.getUserScheme()))
                .build();
    }

    private static String mapStatus(Transaction.TransactionStatus status) {
        return switch (status) {
            case PENDING -> "pending";
            case SUCCESS -> "approved";
            case FAILED, REJECTED -> "rejected";
            case REFUNDED -> "refunded";
            case PROCESSED -> "processed";
        };
    }
}
