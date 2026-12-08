package com.growkaro.backend.DTO;

import com.growkaro.backend.entity.Scheme;

public record DailyDepositTaskCandidate(
        String userSchemeId,
        String depositId,
        Scheme scheme) {
}
