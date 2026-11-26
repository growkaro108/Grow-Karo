package com.growkaro.backend.DTO;

import java.time.Instant;
import java.util.List;

import com.growkaro.backend.entity.Employee;

public record EmployeeProfile(
        String id,
        String name,
        String email,
        String phone,
        String title,
        boolean enabled,
        Instant expiresAt,
        List<String> allowedTabs,
        Instant createdAt,
        Instant updatedAt,
        String role) {

    public static EmployeeProfile from(Employee employee) {
        return new EmployeeProfile(
                employee.getId(),
                employee.getName(),
                employee.getEmail(),
                employee.getPhone(),
                employee.getTitle(),
                employee.isEnabled(),
                employee.getExpiresAt(),
                List.copyOf(employee.getAllowedTabs()),
                employee.getCreatedAt(),
                employee.getUpdatedAt(),
                "EMPLOYEE");
    }
}
