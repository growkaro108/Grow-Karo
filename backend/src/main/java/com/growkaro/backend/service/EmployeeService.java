package com.growkaro.backend.service;

import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCrypt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.growkaro.backend.DTO.EmployeeProfile;
import com.growkaro.backend.DTO.EmployeeRequest;
import com.growkaro.backend.common.General;
import com.growkaro.backend.entity.Employee;
import com.growkaro.backend.enums.ActivityType;
import com.growkaro.backend.repository.EmployeeRepository;
import com.growkaro.backend.security.EmployeeTabs;
import com.growkaro.backend.security.JwtService;

@Service
public class EmployeeService {
    private final EmployeeRepository employeeRepository;
    private final JwtService jwtService;
    private final ActivityLogService activityLogService;
    private final General general;

    public EmployeeService(EmployeeRepository employeeRepository, JwtService jwtService,ActivityLogService activityLogService,General general) {
        this.employeeRepository = employeeRepository;
        this.jwtService = jwtService;
        this.activityLogService=activityLogService;
        this.general=general;
    }


    @Transactional(readOnly = true)
    public List<EmployeeProfile> list() {
        return employeeRepository.findAll().stream()
                .map(EmployeeProfile::from)
                .toList();
    }

    @Transactional
    @CacheEvict(value = "verificationTaskOptions", allEntries = true)
    public EmployeeProfile create(EmployeeRequest request) {
        validate(request, true);
        String email = normalizeEmail(request.email());
        if (employeeRepository.existsByEmailIgnoreCase(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "An employee with this email already exists");
        }

        Employee employee = new Employee();
        employee.setId(UUID.randomUUID().toString());
        apply(employee, request);
        employee.setEmail(email);
        employee.setPasswordHash(BCrypt.hashpw(request.password().trim(), BCrypt.gensalt(12)));
        activityLogService.log(
                     employee.getId(), employee.getName(), "Employee",
                     ActivityType.ACCOUNT_CREATED,
                     employee.getName() + " is created by " + adminName(),
                    "Employee", employee.getId(),
                    Map.of("email", employee.getEmail()));
        return EmployeeProfile.from(employeeRepository.save(employee));
    }

    @Transactional
    @CacheEvict(value = "verificationTaskOptions", allEntries = true)
    public EmployeeProfile update(String id, EmployeeRequest request) {
        validate(request, false);
        Employee employee = employeeRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Employee not found"));
        String email = normalizeEmail(request.email());
        employeeRepository.findByEmailIgnoreCase(email)
                .filter(existing -> !existing.getId().equals(id))
                .ifPresent(existing -> {
                    throw new ResponseStatusException(HttpStatus.CONFLICT, "An employee with this email already exists");
                });

        apply(employee, request);
        employee.setEmail(email);
        if (request.password() != null && !request.password().isBlank()) {
            employee.setPasswordHash(BCrypt.hashpw(request.password().trim(), BCrypt.gensalt(12)));
        }
        activityLogService.log(
                     employee.getId(), employee.getName(), "Employee",
                     ActivityType.ACCOUNT_UPDATED,
                     employee.getName() + " is updated by " + adminName(),
                    "Employee", employee.getId(),
                    Map.of("email", employee.getEmail()));
        return EmployeeProfile.from(employeeRepository.save(employee));
    }

    @Transactional(readOnly = true)
    public EmployeeLogin login(String email, String password) {
        Employee employee = email == null ? null : employeeRepository.findByEmailIgnoreCase(normalizeEmail(email)).orElse(null);
        if (employee == null || password == null || password.isBlank()
                || !BCrypt.checkpw(password, employee.getPasswordHash())
                || !employee.isEnabled()
                || employee.getExpiresAt() == null
                || !employee.getExpiresAt().isAfter(Instant.now())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid or expired employee credentials");
        }
        activityLogService.log(
                     employee.getId(), employee.getName(), "Employee",
                    ActivityType.LOGIN,
                    employee.getName() + " logged in",
                    "Employee", employee.getId(),
                    Map.of("email", employee.getEmail()));
        String token = jwtService.generateToken(
                employee.getId(),
                employee.getEmail(),
                "ROLE_EMPLOYEE",
                java.util.Map.of("name", employee.getName()),
                Date.from(employee.getExpiresAt()));
        return new EmployeeLogin(EmployeeProfile.from(employee), token);
    }

    @Transactional(readOnly = true)
    public boolean hasTabAccess(String employeeId, String tabId) {
        return employeeRepository.findById(employeeId)
                .filter(Employee::isEnabled)
                .filter(employee -> employee.getExpiresAt() != null && employee.getExpiresAt().isAfter(Instant.now()))
                .map(employee -> employee.getAllowedTabs().contains(tabId))
                .orElse(false);
    }

    @Transactional(readOnly = true)
    public boolean hasAnyTabAccess(String employeeId, List<String> tabIds) {
        return employeeRepository.findById(employeeId)
                .filter(Employee::isEnabled)
                .filter(employee -> employee.getExpiresAt() != null && employee.getExpiresAt().isAfter(Instant.now()))
                .map(employee -> employee.getAllowedTabs().stream().anyMatch(tabIds::contains))
                .orElse(false);
    }

    private void validate(EmployeeRequest request, boolean creating) {
        if (request == null || blank(request.name()) || blank(request.email()) || blank(request.phone())
                || request.name().trim().length() > 120 || request.email().trim().length() > 254
                || request.phone().trim().length() > 11
                || (request.title() != null && request.title().trim().length() > 100)
                || !general.validateEmail(request.email())
                || request.expiresAt() == null || !request.expiresAt().isAfter(Instant.now())
                || (creating && (request.password() == null || request.password().trim().length() < 8))
                || (!creating && request.password() != null && !request.password().isBlank()
                        && request.password().trim().length() < 8)
                || request.allowedTabs() == null || request.allowedTabs().isEmpty()
                || request.allowedTabs().stream().anyMatch(tab -> !EmployeeTabs.contains(tab))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid employee details or permissions");
        }
    }

    private void apply(Employee employee, EmployeeRequest request) {
        employee.setName(request.name().trim());
        employee.setPhone(request.phone().trim());
        employee.setTitle(request.title() == null ? null : request.title().trim());
        employee.setEnabled(request.enabled());
        employee.setExpiresAt(request.expiresAt());
        employee.setAllowedTabs(request.allowedTabs().stream().distinct().toList());
    }

    private static boolean blank(String value) {
        return value == null || value.isBlank();
    }

    private static String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private String adminName() {
        String name = general.adminName();
        return name == null || name.isBlank() ? "Super Admin" : name;
    }

    public record EmployeeLogin(EmployeeProfile profile, String token) {
    }
}
