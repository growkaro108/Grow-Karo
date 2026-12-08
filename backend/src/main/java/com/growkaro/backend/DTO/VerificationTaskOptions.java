package com.growkaro.backend.DTO;

import java.util.List;

import com.growkaro.backend.entity.Scheme;

public record VerificationTaskOptions(
        List<EmployeeOption> employees,
        List<SchemeOption> schemes,
        List<String> schemeCategories) {

    public record EmployeeOption(String id, String name, String email) {
    }

    public record SchemeOption(String id, String name, String category) {

        public static SchemeOption toSchemeOption(Scheme scheme) {
            return new SchemeOption(scheme.getSchemeId(), scheme.getSchemeName(), scheme.getSchemeCategory().toString().toUpperCase());
        }
    }
}
