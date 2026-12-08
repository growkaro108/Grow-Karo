package com.growkaro.backend.security;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import com.growkaro.backend.service.EmployeeService;

@ExtendWith(MockitoExtension.class)
class EmployeeTabAuthorizationManagerTest {
    @Mock
    private EmployeeService employeeService;

    @InjectMocks
    private EmployeeTabAuthorizationManager authorizationManager;

    @Test
    void allowsOnlyLiveGrantedTabAccess() {
        var authentication = employeeAuthentication();
        when(employeeService.hasTabAccess("employee-id", "activity")).thenReturn(true);

        assertTrue(authorizationManager.isAllowed(authentication, "/api/admin/activity-logs"));
        verify(employeeService).hasTabAccess("employee-id", "activity");

        when(employeeService.hasTabAccess("employee-id", "activity")).thenReturn(false);
        assertFalse(authorizationManager.isAllowed(authentication, "/api/admin/activity-logs"));
    }

    @Test
    void deniesUnmappedAdminEndpointsToEmployees() {
        assertFalse(authorizationManager.isAllowed(employeeAuthentication(), "/api/admin/unmapped"));
    }

    @Test
    void checksTheTasksPermissionForTaskEndpoints() {
        var authentication = employeeAuthentication();
        when(employeeService.hasTabAccess("employee-id", "tasks")).thenReturn(true);

        assertTrue(authorizationManager.isAllowed(authentication, "/api/admin/tasks"));
        verify(employeeService).hasTabAccess("employee-id", "tasks");

        when(employeeService.hasTabAccess("employee-id", "tasks")).thenReturn(false);
        assertFalse(authorizationManager.isAllowed(authentication, "/api/admin/tasks/task-id/records"));
    }

    private UsernamePasswordAuthenticationToken employeeAuthentication() {
        UserPrincipal principal = new UserPrincipal(
                "employee-id",
                "Employee",
                "employee@example.com",
                "",
                List.of(new SimpleGrantedAuthority("ROLE_EMPLOYEE")));
        return new UsernamePasswordAuthenticationToken(
                principal,
                null,
                principal.getAuthorities());
    }
}
