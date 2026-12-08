package com.growkaro.backend.security;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class EmployeeTabs {
    private static final Map<String, String> TAB_LABELS = new LinkedHashMap<>();

    static {
        TAB_LABELS.put("overview", "Overview");
        TAB_LABELS.put("activity", "Activity Log");
        TAB_LABELS.put("maturity", "Near Maturity");
        TAB_LABELS.put("withdrawals", "Withdrawals");
        TAB_LABELS.put("plans", "Schemes");
        TAB_LABELS.put("SchemeAuditHistory", "Scheme Audit History");
        TAB_LABELS.put("approvals", "Enrollment Approvals");
        TAB_LABELS.put("remitter", "Remitters");
        TAB_LABELS.put("user", "User Management");
        TAB_LABELS.put("issues", "User Issues");
        TAB_LABELS.put("tasks", "Tasks");
        TAB_LABELS.put("reports", "Reports");
        TAB_LABELS.put("settings", "Settings");
    }

    private EmployeeTabs() {
    }

    public static List<Map<String, String>> options() {
        return TAB_LABELS.entrySet().stream()
                .map(entry -> Map.of("id", entry.getKey(), "label", entry.getValue()))
                .toList();
    }

    public static boolean contains(String tabId) {
        return TAB_LABELS.containsKey(tabId);
    }
}
