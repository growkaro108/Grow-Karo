package com.growkaro.backend.controller;

import com.growkaro.backend.DTO.SchemeResponse;
import com.growkaro.backend.common.General;
import com.growkaro.backend.entity.SystemSettings;
import com.growkaro.backend.service.AdminAPIService;
import com.growkaro.backend.service.ApiService;
import com.growkaro.backend.service.SystemSettingsService;

import lombok.extern.slf4j.Slf4j;

import org.springframework.cache.annotation.Cacheable;
import org.springframework.context.annotation.Lazy;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@Slf4j
@RequestMapping("/api")
public class ApiController {

    private final ApiService apiService;
    private final AdminAPIService adminAPIService;
    private final General general;
    private final SystemSettingsService systemSettingsService;

    public ApiController(ApiService apiService, @Lazy AdminAPIService adminAPIService, General general,SystemSettingsService systemSettingsService) {
        this.apiService = apiService;
        this.adminAPIService = adminAPIService;
        this.general = general;
        this.systemSettingsService=systemSettingsService;
    }

    @GetMapping("/health")
    public ResponseEntity<Map<String, Object>> health() {
        return ResponseEntity.ok(apiService.health());
    }

    @GetMapping("/scheme/get")
    public ResponseEntity<Map<String, Object>> getAllScheme(@RequestParam String viewType) {
        try {
            List<SchemeResponse> allScheme = adminAPIService.getAllSchemes(viewType);
            if (allScheme == null){
                log.error("Failed to fetch schemes for viewType: {}", viewType);
                return ResponseEntity.internalServerError().build();
            }
            else
                return ResponseEntity.ok(general.response("success", "Load successfully..", allScheme));
        } catch (Exception e) {
            log.error("Exception while fetching schemes for viewType {}: {}", viewType, e.getMessage());
            return ResponseEntity.internalServerError().build();
        }

    }

    @GetMapping("/home1-graph")
    public ResponseEntity<Map<String, Object>> homeGraph() {
        return ResponseEntity.ok(apiService.homeGraph());
    }

    @GetMapping("/top5-schemes")
    public ResponseEntity<Map<String, Object>> top5Schemes() {
        try {
            Map<String, Object> top5Schemes = apiService.top5Schemes();
            if (top5Schemes == null)
                return ResponseEntity.internalServerError().build();
            else
                return ResponseEntity.ok(top5Schemes);
        } catch (Exception e) {
            return ResponseEntity.internalServerError().build();
        }

    }

    @GetMapping("/config")
    public ResponseEntity<Map<String, Object>> config() {
        return ResponseEntity.ok(apiService.config());
    }

    @GetMapping("/support")
    public ResponseEntity<Map<String, Object>> support() {
        return ResponseEntity.ok(apiService.support());
    }

     @GetMapping("/settings")
    public ResponseEntity<Map<String, Object>> getSettings() {
        try {
            SystemSettings settings = systemSettingsService.getSettings();
            return ResponseEntity.ok(general.response("success", "Settings fetched successfully", settings));
        } catch (Exception e) {
            log.error("Failed to fetch settings: {}", e.getMessage());
            return ResponseEntity.internalServerError().body(general.response("error", e.getMessage(), null));
        }
    }

    // @GetMapping("/search")
    // public ResponseEntity<Map<String, Object>> search(@RequestParam String query)
    // {
    // return ResponseEntity.ok(apiService.search(query));
    // }

    @PostMapping("/contact")
    public ResponseEntity<Map<String, Object>> contact(@RequestBody Map<String, Object> payload) {
        return ResponseEntity.ok(apiService.contact(payload));
    }

}
