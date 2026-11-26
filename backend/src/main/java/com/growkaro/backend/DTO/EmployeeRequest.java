package com.growkaro.backend.DTO;

import java.time.Instant;
import java.util.List;

public record EmployeeRequest(
        String name,
        String email,
        String password,
        String phone,
        String title,
        boolean enabled,
        Instant expiresAt,
        List<String> allowedTabs) {
}
