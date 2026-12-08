package com.growkaro.backend.security;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

import com.growkaro.backend.service.EmployeeService;

@Component
public class EmployeeTabAuthorizationManager {
    private final EmployeeService employeeService;

    public EmployeeTabAuthorizationManager(EmployeeService employeeService) {
        this.employeeService = employeeService;
    }

    public boolean isAllowed(Authentication authentication, String path) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return false;
        }

        boolean isAdmin = authentication.getAuthorities().stream()
                .anyMatch(authority -> "ROLE_ADMIN".equals(authority.getAuthority()));
        if (isAdmin) {
            return true;
        }

        boolean isEmployee = authentication.getAuthorities().stream()
                .anyMatch(authority -> "ROLE_EMPLOYEE".equals(authority.getAuthority()));
        if (!isEmployee || !(authentication.getPrincipal() instanceof UserPrincipal principal)) {
            return false;
        }

        if (path.matches("^/api/admin/user/all$")) {
            return employeeService.hasAnyTabAccess(
                    principal.getId(), java.util.List.of("user", "reports", "overview"));
        }
        String tabId = tabForPath(path);
        return tabId != null && employeeService.hasTabAccess(principal.getId(), tabId);
    }

    private String tabForPath(String path) {
        if (path.matches("^/api/admin/tasks(/.*)?$")) return "tasks";
        if (path.matches("^/api/admin/(activity-types|activity-logs)(/.*)?$")) return "activity";
        if (path.matches("^/api/admin/(maturity)(/.*)?$")) return "maturity";
        if (path.matches("^/api/admin/(transactions|withdrawals)(/.*)?$")) return "withdrawals";
        if (path.matches("^/api/admin/schemes/history(/.*)?$")) return "SchemeAuditHistory";
        if (path.matches("^/api/admin/(scheme)(/.*)?$")) return "plans";
        if (path.matches("^/api/admin/user-scheme/(all-users|approve|reject)(/.*)?$")) return "approvals";
        if (path.matches("^/api/admin/user-scheme(/.*)?$")) return "user";
        if (path.matches("^/api/admin/(user|userProfile|user_scheme)(/.*)?$")) return "user";
        if (path.matches("^/api/admin/(remitter|remitters)(/.*)?$")) return "remitter";
        if (path.matches("^/api/admin/(issues)(/.*)?$") || path.matches("^/api/admin/(unresolved|in_progress|resolved)/issues$")) return "issues";
        if (path.matches("^/api/admin/settings(/.*)?$")) return "settings";
        if (path.matches("^/api/admin/(overview|dashboard|notifications)(/.*)?$")) return "overview";
        if (path.matches("^/api/admin/reports(/.*)?$")) return "reports";
        return null;
    }
}
