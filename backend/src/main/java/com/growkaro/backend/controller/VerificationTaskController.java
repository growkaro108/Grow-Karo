package com.growkaro.backend.controller;

import java.util.List;

import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.growkaro.backend.DTO.VerificationFlagRequest;
import com.growkaro.backend.DTO.VerificationResolutionRequest;
import com.growkaro.backend.DTO.VerificationTaskNotificationView;
import com.growkaro.backend.DTO.VerificationTaskOptions;
import com.growkaro.backend.DTO.VerificationTaskRecordView;
import com.growkaro.backend.DTO.VerificationTaskRequest;
import com.growkaro.backend.DTO.VerificationTaskUpdateRequest;
import com.growkaro.backend.DTO.VerificationTaskView;
import com.growkaro.backend.DTO.PagedResponse;
import com.growkaro.backend.security.UserPrincipal;
import com.growkaro.backend.entity.Notification.ReceiverType;
import com.growkaro.backend.common.NotificationBroadcaster;
import com.growkaro.backend.service.VerificationTaskService;

@RestController
@RequestMapping("/api/admin/tasks")
public class VerificationTaskController {
    private final VerificationTaskService verificationTaskService;
    private final NotificationBroadcaster notificationBroadcaster;

    public VerificationTaskController(
            VerificationTaskService verificationTaskService,
            NotificationBroadcaster notificationBroadcaster) {
        this.verificationTaskService = verificationTaskService;
        this.notificationBroadcaster = notificationBroadcaster;
    }

    @GetMapping
    public List<VerificationTaskView> listTasks(@AuthenticationPrincipal UserPrincipal actor) {
        return verificationTaskService.listTasks(actor);
    }

    @GetMapping("/options")
    public VerificationTaskOptions options(@AuthenticationPrincipal UserPrincipal actor) {
        return verificationTaskService.getOptions(actor);
    }

    @PostMapping
    public VerificationTaskView createTask(
            @AuthenticationPrincipal UserPrincipal actor,
            @RequestBody VerificationTaskRequest request) {
        return verificationTaskService.createTask(actor, request);
    }

    @PutMapping("/{taskId}")
    public VerificationTaskView updateTask(
            @AuthenticationPrincipal UserPrincipal actor,
            @PathVariable String taskId,
            @RequestBody VerificationTaskUpdateRequest request) {
        return verificationTaskService.updateTask(actor, taskId, request);
    }

    @PatchMapping("/{taskId}/pause")
    public VerificationTaskView pauseTask(
            @AuthenticationPrincipal UserPrincipal actor,
            @PathVariable String taskId) {
        return verificationTaskService.setTaskPaused(actor, taskId, true);
    }

    @PatchMapping("/{taskId}/resume")
    public VerificationTaskView resumeTask(
            @AuthenticationPrincipal UserPrincipal actor,
            @PathVariable String taskId) {
        return verificationTaskService.setTaskPaused(actor, taskId, false);
    }

    @GetMapping("/{taskId}/records")
    public PagedResponse<VerificationTaskRecordView> getTaskRecords(
            @AuthenticationPrincipal UserPrincipal actor,
            @PathVariable String taskId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size,
            @RequestParam(defaultValue = "") String search,
            @RequestParam(required = false) String state
        ) {
        return verificationTaskService.getTaskRecords(actor, taskId, page, size, search, state);
    }

    @PostMapping("/{taskId}/records/{recordId}/verify")
    public VerificationTaskRecordView verifyRecords(
            @AuthenticationPrincipal UserPrincipal actor,
            @PathVariable String taskId,
            @PathVariable String recordId) {
        return verificationTaskService.verifyRecord(actor, taskId, recordId);
    }

    @PostMapping(value = "/{taskId}/records/{recordId}/flag", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public VerificationTaskRecordView flagRecord(
            @AuthenticationPrincipal UserPrincipal actor,
            @PathVariable String taskId,
            @PathVariable String recordId,
            @RequestPart("payload") VerificationFlagRequest request,
            @RequestPart(value = "proof", required = false) MultipartFile proof) {
        return verificationTaskService.flagRecord(actor, taskId, recordId, request, proof);
    }

    @PostMapping("/{taskId}/records/{recordId}/resolve")
    public VerificationTaskRecordView resolveRecord(
            @AuthenticationPrincipal UserPrincipal actor,
            @PathVariable String taskId,
            @PathVariable String recordId,
            @RequestBody VerificationResolutionRequest request) {
        return verificationTaskService.resolveRecord(actor, taskId, recordId, request);
    }

    @GetMapping("/notifications")
    public List<VerificationTaskNotificationView> notifications(
            @AuthenticationPrincipal UserPrincipal actor) {
        return verificationTaskService.getNotifications(actor);
    }

    @GetMapping(value = "/notifications/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter streamNotifications(@AuthenticationPrincipal UserPrincipal actor) {
        boolean isAdmin = actor.getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_ADMIN"));
        return notificationBroadcaster.subscribe(
                isAdmin ? ReceiverType.Admin : ReceiverType.Employee,
                actor.getId());
    }

    @PostMapping("/notifications/{notificationId}/read")
    public void markNotificationRead(
            @AuthenticationPrincipal UserPrincipal actor,
            @PathVariable String notificationId) {
        verificationTaskService.markNotificationRead(actor, notificationId);
    }
}
