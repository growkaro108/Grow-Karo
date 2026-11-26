package com.growkaro.backend.controller;

import java.util.List;
import java.util.Map;

import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import com.growkaro.backend.DTO.EmployeeProfile;
import com.growkaro.backend.DTO.EmployeeRequest;
import com.growkaro.backend.common.General;
import com.growkaro.backend.security.EmployeeTabs;
import com.growkaro.backend.security.JwtService;
import com.growkaro.backend.service.EmployeeService;

@RestController
public class EmployeeController {
    private final EmployeeService employeeService;
    private final JwtService jwtService;
    private final General general;

    public EmployeeController(EmployeeService employeeService, JwtService jwtService, General general) {
        this.employeeService = employeeService;
        this.jwtService = jwtService;
        this.general = general;
    }

    @PostMapping("/api/employee/login")
    public ResponseEntity<Map<String, Object>> login(@RequestBody Map<String, String> credentials) {
        EmployeeService.EmployeeLogin login = employeeService.login(
                credentials.get("email"),
                credentials.get("password"));
        ResponseCookie cookie = jwtService.generateJwtCookie(login.token());
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookie.toString())
                .body(general.response("success", "Login successful", login.profile()));
    }

    @PostMapping("/api/employee/logout")
    public ResponseEntity<Map<String, Object>> logout() {
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, jwtService.getCleanJwtCookie().toString())
                .body(general.response("success", "Logout successful", null));
    }

    @GetMapping("/api/admin/employees")
    public List<EmployeeProfile> listEmployees() {
        return employeeService.list();
    }

    @GetMapping("/api/admin/employees/tabs")
    public List<Map<String, String>> listTabs() {
        return EmployeeTabs.options();
    }

    @PostMapping("/api/admin/employees")
    public EmployeeProfile createEmployee(@RequestBody EmployeeRequest request) {
        return employeeService.create(request);
    }

    @PutMapping("/api/admin/employees/{id}")
    public EmployeeProfile updateEmployee(@PathVariable String id, @RequestBody EmployeeRequest request) {
        return employeeService.update(id, request);
    }
}
