package com.growkaro.backend.DTO;

import java.math.BigDecimal;

public record VerificationResolutionRequest(
        String decision,
        String remarks,
        String correctedSchemeId,
        BigDecimal correctedAmount) {
}
