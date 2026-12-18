package com.growkaro.backend.DTO;

import java.time.LocalDateTime;

import java.math.BigDecimal;

public record UserRequest( // userScheme
                String userSchemeId,
                BigDecimal paidAmount,
                LocalDateTime paymentDates,
                Boolean isApproved,
                LocalDateTime requestDate,
                String bondImageURL,
                String bondNumber,
                // scheme
                String schemeName,
                // user
                String name,
                String email,
                String phone,
                String planType,
                Double profitPercentage,
                Integer tenureMonths,
                BigDecimal minimumAmount) {
}
