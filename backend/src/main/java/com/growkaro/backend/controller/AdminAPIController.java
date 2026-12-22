package com.growkaro.backend.controller;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.growkaro.backend.DRO.AddRemitter;
import com.growkaro.backend.DRO.AdminUserProfileUpdateRequest;
import com.growkaro.backend.DRO.ApproveUserScheme;
import com.growkaro.backend.DRO.ManualUserScheme;
import com.growkaro.backend.DRO.MaturitySettlementRequest;
import com.growkaro.backend.DRO.NewNominee;
import com.growkaro.backend.DRO.UserSchemeDetailsUpdateRequest;
import com.growkaro.backend.DRO.UserSchemeLedgerUpdateRequest;
import com.growkaro.backend.DRO.ReceiveSchemeData;
import com.growkaro.backend.DRO.RemitterCredentials;
import com.growkaro.backend.DTO.AddedRemitter;
import com.growkaro.backend.DTO.AdminTransactionResponse;
import com.growkaro.backend.DTO.AdminUser;
import com.growkaro.backend.DTO.PagedResponse;
import com.growkaro.backend.DTO.RemitterResponse;
import com.growkaro.backend.DTO.SchemeAuditProjection;
import com.growkaro.backend.DTO.SchemeResponse;
import com.growkaro.backend.DTO.SchemeUpdateHistory;
import com.growkaro.backend.DTO.SearchUser;
import com.growkaro.backend.DTO.UserFullDetails;
import com.growkaro.backend.common.General;
import com.growkaro.backend.common.BackendHealthBroadcaster;
import com.growkaro.backend.common.NotificationBroadcaster;
import com.growkaro.backend.entity.Notification.ReceiverType;
import com.growkaro.backend.entity.User;
import com.growkaro.backend.entity.Remitter;
import com.growkaro.backend.entity.NotificationContentBuilder.EssentialActionType;
import com.growkaro.backend.entity.SupportIssue.Status;
import com.growkaro.backend.entity.SystemSettings;
import com.growkaro.backend.service.AdminAPIService;
import com.growkaro.backend.service.EmailService;
import com.growkaro.backend.service.CrucialNotificationService;
import com.growkaro.backend.service.SystemSettingsService;

import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@RestController
@RequestMapping("/api/admin")
public class AdminAPIController {

    private final AdminAPIService adminAPIService;
    private final EmailService emailService;
    private final General general;
    private final NotificationBroadcaster notificationBroadcaster;
    private final BackendHealthBroadcaster backendHealthBroadcaster;
    private final CrucialNotificationService crucialNotificationService;
    private final SystemSettingsService systemSettingsService;

    private static final Set<String> ALLOWED_IMAGE_TYPES = Set.of("image/jpeg", "image/png", "image/webp", "image/jpg");
    private static final String PDF_CONTENT_TYPE = "application/pdf";
    private static final long MAX_FILE_SIZE_BYTES = 2L * 1024 * 1024;

    public AdminAPIController(AdminAPIService adminAPIService, EmailService emailService, General general,
            NotificationBroadcaster notificationBroadcaster, BackendHealthBroadcaster backendHealthBroadcaster,
            CrucialNotificationService crucialNotificationService, SystemSettingsService systemSettingsService) {
        this.adminAPIService = adminAPIService;
        this.emailService = emailService;
        this.general = general;
        this.notificationBroadcaster = notificationBroadcaster;
        this.backendHealthBroadcaster = backendHealthBroadcaster;
        this.crucialNotificationService = crucialNotificationService;
        this.systemSettingsService = systemSettingsService;
    }

    @GetMapping("/overview")
    public ResponseEntity<Map<String, Object>> getOverview() {
        try {
            Map<String, Object> stats = adminAPIService.getOverviewStats();
            return ResponseEntity.ok(general.response("success", "Overview stats fetched", stats));
        } catch (Exception e) {
            log.error("Failed to fetch overview stats: {}", e.getMessage());
            return ResponseEntity.internalServerError().body(general.response("error", e.getMessage(), null));
        }
    }

    @GetMapping(value = "/overview/health/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter streamOverviewHealth() {
        return backendHealthBroadcaster.subscribe();
    }

    @PostMapping("/scheme/create")
    public ResponseEntity<Map<String, Object>> createScheme(@RequestBody ReceiveSchemeData schemeData) {
        try {
            if (schemeData == null) {
                return ResponseEntity.badRequest().build();
            }
            String adminName = general.adminName();
            if (adminName == null || adminName.isEmpty()) {
                return ResponseEntity.status(401).body(general.response("error", "Admin not found", null));
            }

            boolean status = adminAPIService.createScheme(schemeData);
            if (status) {
                List<SchemeResponse> schemes = adminAPIService.getAllSchemes("admin");
                return ResponseEntity
                        .ok(general.response("success", schemeData.schemeName() + " saved successfully..", schemes));
            } else {
                return ResponseEntity
                        .ok(general.response("error", schemeData.schemeName() + " failed to save..", schemeData));
            }
        } catch (Exception e) {
            log.error("Error while creating scheme: " + e.getMessage());
            return ResponseEntity.internalServerError().build();
        }
    }

    @PutMapping("/scheme/update")
    public ResponseEntity<Map<String, Object>> updateScheme(@RequestBody ReceiveSchemeData updateScheme) {
        String adminName = general.adminName();
        if (adminName == null || adminName.isEmpty()) {
            return ResponseEntity.status(401).body(general.response("error", "Admin not found", null));
        }
        if (updateScheme == null || updateScheme.schemeId() == null || updateScheme.schemeId().isEmpty()) {
            log.error("Invalid scheme data: {}", updateScheme);
            return ResponseEntity.badRequest().body(general.response("error", "Invalid scheme data", null));
        }
        try {
            List<SchemeResponse> updatedSchemes = adminAPIService.updateScheme(updateScheme.schemeId(), updateScheme);

            String schemeName = updatedSchemes.stream()
                    .filter(s -> updateScheme.schemeId().equals(s.schemeId()))
                    .map(SchemeResponse::schemeName)
                    .findFirst()
                    .orElse("");

            return ResponseEntity.ok(general.response("success", schemeName + " is updated..", updatedSchemes));
        } catch (Exception e) {
            log.error("Error while updating scheme: {}", e.getMessage(), e);
            return ResponseEntity.internalServerError()
                    .body(general.response("error", "Failed to update scheme", null));
        }
    }

    @DeleteMapping("/scheme/delete/{id}")
    public ResponseEntity<Boolean> deleteScheme(@PathVariable String id) {
        boolean status = adminAPIService.removeScheme(id);
        return status ? ResponseEntity.ok(true) : ResponseEntity.internalServerError().build();
    }

    @GetMapping("/user-scheme/all-users")
    public ResponseEntity<Map<String, Object>> getAllUsersRequests(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "all") String status,
            @RequestParam(defaultValue = "") String query) {
        int safePage = Math.min(Math.max(page, 1), 500);
        int safeSize = Math.min(Math.max(size, 1), 100);
        return ResponseEntity.ok(adminAPIService.getAllUsersRequests(safePage, safeSize, status, query));
    }

    @PostMapping("/user-scheme/add")
    public ResponseEntity<Map<String, Object>> addManualUserScheme(@RequestBody ManualUserScheme request) {
        if (request == null) {
            return ResponseEntity.badRequest().body(general.response("error", "Invalid request", null));
        }
        return ResponseEntity.ok(adminAPIService.addManualUserScheme(request));
    }

    @GetMapping("/user/{userId}/nominees")
    public ResponseEntity<Map<String, Object>> getUserNominees(@PathVariable String userId) {
        return ResponseEntity
                .ok(general.response("success", "Nominees fetched", adminAPIService.getUserNominees(userId)));
    }

    @PostMapping("/user/{userId}/nominees")
    public ResponseEntity<Map<String, Object>> addUserNominee(
            @PathVariable String userId,
            @RequestBody NewNominee request) {
        return ResponseEntity.ok(adminAPIService.addUserNominee(userId, request));
    }

    @PutMapping("/user/{userId}/nominees/{nomineeId}")
    public ResponseEntity<Map<String, Object>> updateUserNominee(
            @PathVariable String userId,
            @PathVariable String nomineeId,
            @RequestBody NewNominee request) {
        return ResponseEntity.ok(adminAPIService.updateUserNominee(userId, nomineeId, request));
    }

    @DeleteMapping("/user/{userId}/nominees/{nomineeId}")
    public ResponseEntity<Map<String, Object>> deleteUserNominee(
            @PathVariable String userId,
            @PathVariable String nomineeId) {
        Map<String, Object> response = adminAPIService.deleteUserNominee(userId, nomineeId);
        return "success".equals(response.get("status"))
                ? ResponseEntity.ok(response)
                : ResponseEntity.badRequest().body(response);
    }

    @PutMapping("/user-scheme/{userSchemeId}/ledger")
    public ResponseEntity<Map<String, Object>> updateUserSchemeLedger(
            @PathVariable String userSchemeId,
            @RequestBody UserSchemeLedgerUpdateRequest request) {
        return ResponseEntity.ok(adminAPIService.updateUserSchemeLedger(userSchemeId, request));
    }

    @PutMapping("/user-scheme/{userSchemeId}/details")
    public ResponseEntity<Map<String, Object>> updateUserSchemeDetails(
            @PathVariable String userSchemeId,
            @RequestBody UserSchemeDetailsUpdateRequest request) {
        return ResponseEntity.ok(adminAPIService.updateUserSchemeDetails(userSchemeId, request));
    }

    @PutMapping("/user-scheme/approve")
    public ResponseEntity<Map<String, Object>> activateUserScheme(@RequestBody ApproveUserScheme approveUserScheme) {
        if ("".equals(approveUserScheme.userSchemeId()) ||
                approveUserScheme.userSchemeId() == null
                || approveUserScheme.paidAmount() == null) {
            return ResponseEntity.badRequest().build();
        }
        return ResponseEntity
                .ok(adminAPIService.activateUsersScheme(approveUserScheme.userId(), approveUserScheme.userSchemeId(),
                        approveUserScheme.paidAmount(), approveUserScheme.paidDate(), approveUserScheme.amountFrom(),
                        approveUserScheme.submitTo(), approveUserScheme.totalInterestPercentage(),
                        approveUserScheme.tenureMonths()));
    }

    @PutMapping("/user-scheme/reject/{userSchemeId}")
    public ResponseEntity<Map<String, Object>> rejectUserScheme(@PathVariable String userSchemeId) {
        return ResponseEntity.ok(adminAPIService.rejectUserScheme(userSchemeId));
    }

    @PostMapping(value = "/user_scheme/add-bond/{userId}/{userSchemeId}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Map<String, Object>> addBondDetails(
            @PathVariable String userId,
            @PathVariable String userSchemeId,
            @RequestParam(required = false) String bondNumber,
            @RequestParam(name = "image", required = false) MultipartFile image,
            @RequestParam(required = false, defaultValue = "false") boolean isUpdate) {

        boolean hasBondNumber = bondNumber != null && !bondNumber.isBlank();
        boolean hasImage = image != null && !image.isEmpty();

        if (userSchemeId == null || userSchemeId.isBlank() || (!hasBondNumber && !hasImage)) {
            return ResponseEntity.ok(general.response("error", "Invalid request.", null));
        }

        try {
            if (hasImage) {
                if (image.getSize() > MAX_FILE_SIZE_BYTES) {
                    return ResponseEntity.status(413).body(
                            general.response("error", "File must not exceed 2 MB.", null));
                }

                String contentType = image.getContentType();
                if (contentType == null || (!ALLOWED_IMAGE_TYPES.contains(contentType.toLowerCase())
                        && !PDF_CONTENT_TYPE.equalsIgnoreCase(contentType))) {
                    return ResponseEntity
                            .ok(general.response("error", "Only JPG, PNG, WEBP, or PDF files are allowed.", null));
                }
            }

            return ResponseEntity.ok(adminAPIService.addBondDetails(userId, userSchemeId, bondNumber, image, isUpdate));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(general.response("error", e.getMessage(), null));
        } catch (Exception e) {
            log.error("Error in adding bond details for userSchemeId={}, bondNumber={}", userSchemeId, bondNumber, e);
            return ResponseEntity.ok(general.response("error", e.getMessage(), null));
        }
    }

    @GetMapping("/activity-types")
    public List<String> getTypes() {
        return adminAPIService.getAllStoredActivityTypes();
    }

    @GetMapping("/transactions")
    public ResponseEntity<Map<String, Object>> list(
            @RequestParam(defaultValue = "pending") String filter,
            @RequestParam(defaultValue = "0") int offset,
            @RequestParam(defaultValue = "10") int limit) {
        if (filter.isBlank() || offset < 0 || limit > 50
                || limit < 1) {
            log.error("Invalid request: " + filter + " " + offset + " " + limit);
            return ResponseEntity.ok(general.response("error", "Invalid request.", null));
        }
        PagedResponse<AdminTransactionResponse> transactions = adminAPIService.getTransactions(
                filter,
                offset, limit);
        if (transactions == null) {
            return ResponseEntity.ok(general.response("error", "No transactions found", null));
        }
        return ResponseEntity.ok(general.response("success", "Transactions fetched successfully", transactions));
    }

    @PatchMapping("/transactions/{id}/approve/{remId}")
    public ResponseEntity<Map<String, Object>> approve(
            @PathVariable String id, @PathVariable String remId) {
        AdminTransactionResponse transaction = adminAPIService.approve(id, remId);
        if (transaction == null) {
            log.error("Transaction(Approve) not found: " + id);
            return ResponseEntity.ok(general.response("error", "Transaction not found", null));
        }
        return ResponseEntity.ok(general.response("success", "Transaction approved successfully", transaction));
    }

    @PatchMapping("/transactions/{id}/reject")
    public ResponseEntity<Map<String, Object>> reject(@PathVariable String id, @RequestBody(required = false) String body) {

        String reason = (body != null && !body.isBlank()) ? body : null;
        System.out.println("reason is: "+body+"\n"+reason);
        AdminTransactionResponse transaction = adminAPIService.reject(id, reason);
        if (transaction == null) {
            log.error("Transaction(Reject) not found: " + id);
            return ResponseEntity.ok(general.response("error", "Transaction not found", null));
        }
        return ResponseEntity.ok(general.response("success", "Transaction rejected successfully", transaction));
    }

    @GetMapping("/user/search/{query}")
    public ResponseEntity<Map<String, Object>> searchUser(@PathVariable String query) {
        if (query == null || query.isBlank()) {
            return ResponseEntity.ok(general.response("error", "Invalid request.", null));
        }
        List<SearchUser> users = adminAPIService.searchUser(query);
        if (users == null) {
            return ResponseEntity.ok(general.response("error", "No users found", null));
        }
        return ResponseEntity.ok(general.response("success", "Users fetched successfully", users));
    }

    @PostMapping("/remitter/add")
    public ResponseEntity<Map<String, Object>> addRemitter(@RequestBody AddRemitter addRemitter) {
        if (addRemitter == null
                || addRemitter.getOrganizationName().isBlank()
                || addRemitter.getAadharNumber().isBlank() || addRemitter.getPanNumber().isBlank()
                || addRemitter.getAllocationLimit().compareTo(BigDecimal.ZERO) <= 0) {
            return ResponseEntity.ok(general.response("info", "Invalid request.", null));
        }

        try {
            AddedRemitter ar = adminAPIService.createRemitter(addRemitter);
            return ResponseEntity.ok(general.response("success", "Remitter added successfully", ar));
        } catch (Exception e) {
            log.error("Error while adding remitter: " + e.getMessage(), e);
            return ResponseEntity.internalServerError().body(general.response("error",
                    e.getMessage(), null));
        }
    }

    @GetMapping("/remitters")
    private ResponseEntity<Map<String, Object>> remitterList(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int limit) {
        if (limit <= 0 || limit > 10 || page < 0) {
            return ResponseEntity.ok(general.response("info", "Invalid request.", null));
        }
        try {
            Pageable pageable = PageRequest.of(page, limit, Sort.by(Sort.Direction.DESC, "createdAt"));
            PagedResponse<RemitterResponse> remitters = adminAPIService.getAllRemitters(pageable);
            if (remitters == null) {
                return ResponseEntity.ok(general.response("error", "No remitters found", null));
            }
            return ResponseEntity.ok(general.response("success", "Remitters fetched successfully", remitters));
        } catch (Exception e) {
            log.error("Error while fetching remitters: " + e.getMessage(), e);
            return ResponseEntity.ok(general.response("error", e.getMessage(), null));
        }
    }

    @PatchMapping("/remitter/update/{id}")
    public ResponseEntity<Map<String, Object>> updateRemitter(@PathVariable String id,
            @RequestBody AddRemitter updateRemitter) {
        if (id == null || id.isBlank() || updateRemitter == null) {
            return ResponseEntity.ok(general.response("error", "Invalid request.", null));
        }
        try {
            Boolean isupdatedRemitter = adminAPIService.updateRemitter(id, updateRemitter);
            return ResponseEntity.ok(general.response("success", "Remitter updated successfully", isupdatedRemitter));
        } catch (Exception e) {
            log.error("Error while updating remitter: " + e.getMessage());
            return ResponseEntity.ok(general.response("error", e.getMessage(), null));
        }
    }

    @DeleteMapping("/remitter/delete/{id}")
    public ResponseEntity<Map<String, Object>> deleteRemitter(@PathVariable String id) {
        if (id == null || id.isBlank()) {
            return ResponseEntity.ok(general.response("error", "Invalid request.", null));
        }
        try {
            Boolean isRemoved = adminAPIService.removeRemitter(id);
            return ResponseEntity.ok(general.response("success", "Remitter removed successfully", isRemoved));
        } catch (Exception e) {
            log.error("Error while removing remitter: " + e.getMessage());
            return ResponseEntity.ok(general.response("error", e.getMessage(), null));
        }
    }

    @PostMapping("/remitter/send-crendentials")
    public ResponseEntity<Map<String, Object>> sendCrendentials(@RequestBody RemitterCredentials CredentialPayload) {
        if (CredentialPayload == null) {
            return ResponseEntity.ok(general.response("error", "Invalid request.", null));
        }
        try {
            // System.out.println(CredentialPayload);
            // return ResponseEntity.ok(general.response("success", "Crendentials sent
            // successfully", true));

            emailService.sendCrendentialsToRemitter(CredentialPayload);
            return ResponseEntity.ok(general.response("success", "Crendentials sent successfully", true));
        } catch (Exception e) {
            log.error("Error while sending crendentials: " + e.getMessage());
            return ResponseEntity.ok(general.response("error",
                    e.getMessage(), null));
        }
    }

    @GetMapping("/notifications")
    public ResponseEntity<Map<String, Object>> getNotifications(
            @RequestParam(required = false, defaultValue = "1") int page,
            @RequestParam(required = false, defaultValue = "20") int size) {
        return ResponseEntity.ok(adminAPIService.getAdminNotifications(page, size));
    }

    @PostMapping("/notifications/read")
    public ResponseEntity<Map<String, Object>> markNotificationsAsRead(
            @RequestBody(required = false) List<String> notificationIds) {
        return ResponseEntity.ok(adminAPIService.markAdminNotificationsAsRead(notificationIds));
    }

    @GetMapping(value = "/notifications/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter streamAdminNotifications(
            @RequestParam(required = false, defaultValue = "GLOBAL") String adminId) {
        return notificationBroadcaster.subscribe(ReceiverType.Admin, adminId);
    }

    @GetMapping("/user/all")
    public ResponseEntity<Map<String, Object>> getAllUser(@RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size, @RequestParam(defaultValue = "") String query,
            @RequestParam(defaultValue = "all") String schemeFilter,
            @RequestParam(defaultValue = "true") boolean newestFirst,
            @RequestParam(defaultValue = "general") String type) {
        int safePage = Math.min(Math.max(page, 1), 500);
        int safeSize = Math.min(Math.max(size, 1), 1000);
        Sort.Direction direction = newestFirst ? Sort.Direction.DESC : Sort.Direction.ASC;
        Pageable pageable = PageRequest.of(safePage - 1, safeSize,
                Sort.by(direction, "createdAt").and(Sort.by(direction, "id")));
        try {
            PagedResponse<AdminUser> users = adminAPIService.getAllUsers(query, pageable, schemeFilter, type);
            if (users == null) {
                return ResponseEntity.ok(general.response("error", "No users found", null));
            }
            return ResponseEntity.ok(general.response("success", "Users fetched successfully", users));
        } catch (Exception e) {
            log.error("Error while fetching users: " + e.getMessage());
            return ResponseEntity.badRequest().body(general.response("error", e.getMessage(), null));
        }
    }

    @PostMapping("/user/bulk")
    public ResponseEntity<Map<String, Object>> addBulkUsers(@RequestBody List<Map<String, Object>> usersPayload) {
        try {
            Map<String, Object> result = adminAPIService.addBulkUsers(usersPayload);
            return ResponseEntity.ok(general.response("success", "Bulk user processing completed", result));
        } catch (Exception e) {
            log.error("Error in bulk user registration: {}", e.getMessage(), e);
            return ResponseEntity.badRequest()
                    .body(general.response("error", "Bulk registration failed: " + e.getMessage(), null));
        }
    }

    @PostMapping(value = "/user/bulk-csv", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Map<String, Object>> addBulkUsersCsv(@RequestParam("file") MultipartFile file) {
        try {
            Map<String, Object> result = adminAPIService.addBulkUsersFromCsv(file);
            return ResponseEntity.ok(general.response("success", "CSV user processing completed", result));
        } catch (Exception e) {
            log.error("Error in CSV bulk user registration: {}", e.getMessage(), e);
            return ResponseEntity.badRequest()
                    .body(general.response("error", "CSV bulk registration failed: " + e.getMessage(), null));
        }
    }

    @GetMapping("/{status}/issues")
    public Map<String, Object> issues(@PathVariable String status,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int limit) {
        if (page < 1 || limit <= 0 || limit > 20 || page > 100) {
            page = 1;
            limit = 10;
        }
        try {
            // The API accepts 1-based page numbers; Spring Data uses a 0-based index.
            Pageable pageable = PageRequest.of(page - 1, limit, Sort.by(Sort.Direction.DESC, "createdAt"));
            if (status == null || status.isBlank()) {
                log.warn("Invalid status for issues: {}", status);
                return general.response("error", "Invalid status.", null);
            }
            Status askedStatus = null;
            switch (status.toLowerCase()) {
                case "unresolved":
                    askedStatus = Status.OPEN;
                    break;
                case "in_progress":
                    askedStatus = Status.IN_PROGRESS;
                    break;
                case "resolved":
                    askedStatus = Status.CLOSED;
                    break;
                default:
                    return general.response("error", "Invalid status.", null);
            }
            var result = adminAPIService.issues(askedStatus, pageable);
            if (result == null) {
                return general.response("error", "Failed to fetch issues", null);
            }
            return general.response("success", "Issues fetched successfully", result);
        } catch (Exception e) {
            log.error("Error while fetching issues: " + e.getMessage());
            return general.response("error",
                    "something went wrong..", null);
        }
    }

    @PutMapping("/issues/send-reply")
    public ResponseEntity<Map<String, Object>> sendReply(@RequestBody Map<String, String> payload) {
        try {
            return ResponseEntity.ok(adminAPIService.sendReply(
                    general.stringValue(payload.get("issueId")),
                    general.stringValue(payload.get("reply"))));
        } catch (Exception e) {
            log.error("Error while sending reply: " + e.getMessage());
            return ResponseEntity.ok(general.response("error",
                    e.getMessage(), null));
        }
    }

    @PutMapping("/issues/{id}/mark-resolved")
    public ResponseEntity<Map<String, Object>> markResolved(@PathVariable String id) {
        try {
            return ResponseEntity.ok(adminAPIService.markIssueResolved(id));
        } catch (Exception e) {
            log.error("Error while marking issue resolved: " + e.getMessage());
            return ResponseEntity.ok(general.response("error", "something went wrong..", null));
        }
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

    @PutMapping("/settings")
    public ResponseEntity<Map<String, Object>> updateSettings(@RequestBody SystemSettings settings) {
        System.out.println("Received settings update request: " + settings);
        try {
            SystemSettings updatedSettings = systemSettingsService.updateSettings(settings);
            return ResponseEntity.ok(general.response("success", "Settings updated successfully", updatedSettings));
        } catch (Exception e) {
            log.error("Failed to update settings: {}", e.getMessage());
            return ResponseEntity.internalServerError().body(general.response("error", e.getMessage(), null));
        }
    }

    @GetMapping("/schemes/history")
    public ResponseEntity<Map<String, Object>> schemeUpdateHistory() {
        int offset = 0;
        int limit = 40;
        try {
            PagedResponse<SchemeAuditProjection> history = adminAPIService.findDistinctSchemeIdAndNameFromAudit(offset,
                    limit);
            return ResponseEntity
                    .ok(general.response("success", "Scheme update history fetched successfully...", history));
        } catch (Exception e) {
            log.error("Error while fetching scheme update history: " + e.getMessage(), e);
            return ResponseEntity.internalServerError()
                    .body(general.response("error", "something went wrong..", null));
        }
    }

    @GetMapping("/schemes/history/{id}")
    public ResponseEntity<Map<String, Object>> selectedSchemeUpdateHistory(@PathVariable String id) {
        int offset = 0;
        int limit = 20;
        if (!general.isValidSchemeId(id)) {
            return ResponseEntity.badRequest().body(general.response("error", "Invalid Id..", Map.of()));
        }
        try {
            PagedResponse<SchemeUpdateHistory> selectedSchemeHistory = adminAPIService.getSelectedSchemeHistory(id,
                    offset, limit);
            return ResponseEntity.ok(general.response("success", "Fetch successfully...", selectedSchemeHistory));
        } catch (Exception e) {
            log.error("error while fetching selected scheme history, because {}", e.getMessage());
            return ResponseEntity.internalServerError().build();
        }

    }

    @PostMapping("/maturity/user")
    public ResponseEntity<Map<String, Object>> getNearMaturityUser(@RequestBody Map<String, Object> payload) {
        String query = general.stringValue(payload.get("query"));
        int maturityDays = general.intValue(payload.get("maturityDays"));
        int page = general.intValue(payload.get("page"));
        int size = general.intValue(payload.get("size"));

        // System.out.println(query + "\n" + maturityDays + "\n" + page + "\n" + size);

        Pageable pageable = PageRequest.of(page - 1, size, Sort.by(Sort.Direction.ASC, "maturityDate"));
        var result = adminAPIService.getNearMaturityUser(query, maturityDays, pageable);
        if (result == null) {
            return ResponseEntity.internalServerError().build();
        }
        return ResponseEntity.ok(general.response("success", "Fetched successfully...", result));

    }

    @PostMapping("/maturity/profit-due")
    public ResponseEntity<Map<String, Object>> getDuePensionProfits(@RequestBody Map<String, Object> payload) {
        String query = general.stringValue(payload.get("query"));
        int days = Math.max(0, Math.min(365, general.intValue(payload.get("days"))));
        int page = Math.max(1, general.intValue(payload.get("page")));
        int size = Math.max(1, Math.min(100, general.intValue(payload.get("size"))));
        Pageable pageable = PageRequest.of(page - 1, size);
        var result = adminAPIService.getDuePensionProfits(query, days, pageable);
        return ResponseEntity.ok(general.response("success", "Fetched due pension profits", result));
    }

    @PutMapping("/maturity/profit-due/{ledgerId}/paid")
    public ResponseEntity<Map<String, Object>> markPensionProfitPaid(@PathVariable Long ledgerId) {
        Map<String, Object> result = adminAPIService.markPensionProfitPaid(ledgerId);
        return ResponseEntity.ok(result);
    }

    @PostMapping(value = "/maturity/user/{userSchemeId}/settlement", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Map<String, Object>> settleMaturedScheme(
            @PathVariable String userSchemeId,
            @RequestPart("data") MaturitySettlementRequest request,
            @RequestPart(value = "proof", required = false) MultipartFile proof) {
        return ResponseEntity.ok(adminAPIService.settleMaturedScheme(userSchemeId, request, proof));
    }

    @GetMapping("/userProfile/{userId}")
    public ResponseEntity<Map<String, Object>> getUserProfile(@PathVariable String userId) {
        // System.out.println("UserId is" + userId);
        try {
            if (!general.isValidId(userId)) {
                return ResponseEntity.badRequest().build();
            }
            UserFullDetails up = adminAPIService.userProfile(userId);
            if (up == null) {
                return ResponseEntity.ok(general.response("info", "No user Found..", Map.of()));
            }
            return ResponseEntity.ok(general.response("success", "User Found..", up));

        } catch (Exception e) {
            log.error("Error while fetching userprofile userId : {}", userId, e);
            return ResponseEntity.internalServerError().build(); // Added missing return
        }
    }

    @PutMapping("/user/{userId}/profile")
    public ResponseEntity<Map<String, Object>> updateUserProfile(
            @PathVariable String userId,
            @RequestBody AdminUserProfileUpdateRequest request) {
        if (!general.isValidId(userId) || request == null) {
            return ResponseEntity.badRequest().body(general.response("error", "Invalid request", null));
        }
        Map<String, Object> response = adminAPIService.updateUserProfile(userId, request);
        return "success".equals(response.get("status"))
                ? ResponseEntity.ok(response)
                : ResponseEntity.badRequest().body(response);
    }

    // pendings

    @PutMapping("/issues/{issueId}/resolve")
    public ResponseEntity<Map<String, Object>> resolveIssue(@PathVariable String issueId) {
        return ResponseEntity.ok(adminAPIService.resolveIssue(issueId));
    }

    // @GetMapping("/remitters")
    // public ResponseEntity<Map<String, Object>> remitters(@RequestParam(required =
    // false) String page) {
    // return ResponseEntity.ok(adminAPIService.remitters(page));
    // }

    // @GetMapping("/fundraiser-codes")
    // public ResponseEntity<Map<String, Object>>
    // fundraiserCodes(@RequestParam(required = false) String page) {
    // return ResponseEntity.ok(adminAPIService.fundraiserCodes(page));
    // }

    // @PostMapping("/fundraiser-codes")
    // public ResponseEntity<Map<String, Object>> createFundraiserCode(@RequestBody
    // Map<String, Object> payload) {
    // return ResponseEntity.ok(adminAPIService.createFundraiserCode(payload));
    // }

    @PostMapping("/notifications/send-essential")
    public ResponseEntity<Map<String, Object>> sendEssentialNotification(
            @RequestBody Map<String, Object> payload) {
        try {
            String actionStr = general.stringValue(payload.get("action"));
            String userId = general.stringValue(payload.get("userId"));
            String remitterId = general.stringValue(payload.get("remitterId"));
            String actionUrl = general.stringValue(payload.get("actionUrl"));
            @SuppressWarnings("unchecked")
            Map<String, Object> params = (Map<String, Object>) payload.getOrDefault("params", Map.of());

            EssentialActionType action = EssentialActionType.valueOf(actionStr);
            User user = userId != null ? adminAPIService.getUserById(userId) : null;
            Remitter remitter = remitterId != null ? adminAPIService.getRemitterById(remitterId) : null;

            crucialNotificationService.notifyAllForEssentialAction(
                    action,
                    user,
                    List.of(), // default to broadcast via SSE to all admins
                    remitter,
                    actionUrl,
                    params);

            return ResponseEntity.ok(general.response("ok", "Essential notifications dispatched successfully", null));
        } catch (Exception e) {
            log.error("Failed to send essential notifications: {}", e.getMessage());
            return ResponseEntity.badRequest().body(general.response("error", e.getMessage(), null));
        }
    }

}
