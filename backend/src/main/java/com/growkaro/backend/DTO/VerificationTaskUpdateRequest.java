package com.growkaro.backend.DTO;

import java.time.LocalDate;

public record VerificationTaskUpdateRequest(
        String assigneeId,
        String priority,
        LocalDate dueDate,
        String instructions) {
}
