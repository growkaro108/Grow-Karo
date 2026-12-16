package com.growkaro.backend.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import com.growkaro.backend.DTO.VerificationFlagRequest;
import com.growkaro.backend.DTO.DailyDepositTaskCandidate;
import com.growkaro.backend.DTO.PagedResponse;
import com.growkaro.backend.DTO.VerificationResolutionRequest;
import com.growkaro.backend.DTO.VerificationTaskNotificationView;
import com.growkaro.backend.DTO.VerificationTaskOptions;
import com.growkaro.backend.DTO.VerificationTaskOptions.EmployeeOption;
import com.growkaro.backend.DTO.VerificationTaskOptions.SchemeOption;
import com.growkaro.backend.DTO.VerificationTaskRecordView;
import com.growkaro.backend.DTO.VerificationTaskRequest;
import com.growkaro.backend.DTO.VerificationTaskUpdateRequest;
import com.growkaro.backend.DTO.VerificationTaskRecordSource;
import com.growkaro.backend.DTO.VerificationTaskStateCount;
import com.growkaro.backend.DTO.VerificationTaskView;
import com.growkaro.backend.entity.Employee;
import com.growkaro.backend.entity.DailyDeposit;
import com.growkaro.backend.entity.Notification;
import com.growkaro.backend.entity.Notification.ActionType;
import com.growkaro.backend.entity.Notification.NotificationType;
import com.growkaro.backend.entity.Notification.ReceiverType;
import com.growkaro.backend.entity.Scheme;
import com.growkaro.backend.entity.User;
import com.growkaro.backend.entity.UserScheme;
import com.growkaro.backend.entity.VerificationTask;
import com.growkaro.backend.entity.VerificationTaskAudit;
import com.growkaro.backend.entity.VerificationTaskFlagDetails;
import com.growkaro.backend.entity.VerificationTaskRecord;
import com.growkaro.backend.enums.SchemeCategory;
import com.growkaro.backend.enums.VerificationRecordStatus;
import com.growkaro.backend.enums.VerificationRecordType;
import com.growkaro.backend.enums.VerificationTaskCategory;
import com.growkaro.backend.enums.VerificationTaskScopeType;
import com.growkaro.backend.repository.EmployeeRepository;
import com.growkaro.backend.repository.NotificationRepository;
import com.growkaro.backend.repository.SchemeRepository;
import com.growkaro.backend.repository.UserRepository;
import com.growkaro.backend.repository.UserSchemeRepository;
import com.growkaro.backend.repository.VerificationTaskAuditRepository;
import com.growkaro.backend.repository.VerificationTaskRecordRepository;
import com.growkaro.backend.repository.VerificationTaskRepository;
import com.growkaro.backend.security.UserPrincipal;
import com.growkaro.backend.common.General;
import com.growkaro.backend.common.NotificationBroadcaster;
import com.growkaro.backend.common.UserSchemeTaskSyncEvent;

@Service
public class VerificationTaskService {
    private static final Set<String> PRIORITIES = Set.of("LOW", "MEDIUM", "HIGH");
    private static final Set<String> ENROLLMENT_REASONS = Set.of(
            "WRONG_USER_ACCOUNT", "DUPLICATE_ENROLLMENT", "INCORRECT_SCHEME_TIER", "OTHER");
    private static final Set<String> DEPOSIT_REASONS = Set.of(
            "AMOUNT_MISMATCH", "INVALID_DUPLICATE_UTR", "WRONG_USER_CREDIT", "MISSING_PAYMENT_PROOF", "OTHER");
    private final VerificationTaskRepository taskRepository;
    private final VerificationTaskRecordRepository recordRepository;
    private final VerificationTaskAuditRepository auditRepository;
    private final EmployeeRepository employeeRepository;
    private final UserSchemeRepository userSchemeRepository;
    private final SchemeRepository schemeRepository;
    private final UserRepository userRepository;
    private final NotificationRepository notificationRepository;
    private final NotificationBroadcaster notificationBroadcaster;
    private final EmployeeService employeeService;
    private final LocalFileStorageService fileStorageService;
    private final General general;

    public VerificationTaskService(
            VerificationTaskRepository taskRepository,
            VerificationTaskRecordRepository recordRepository,
            VerificationTaskAuditRepository auditRepository,
            EmployeeRepository employeeRepository,
            UserSchemeRepository userSchemeRepository,
            SchemeRepository schemeRepository,
            UserRepository userRepository,
            NotificationRepository notificationRepository,
            NotificationBroadcaster notificationBroadcaster,
            EmployeeService employeeService,
            LocalFileStorageService fileStorageService,
            General general) {
        this.taskRepository = taskRepository;
        this.recordRepository = recordRepository;
        this.auditRepository = auditRepository;
        this.employeeRepository = employeeRepository;
        this.userSchemeRepository = userSchemeRepository;
        this.schemeRepository = schemeRepository;
        this.userRepository = userRepository;
        this.notificationRepository = notificationRepository;
        this.notificationBroadcaster = notificationBroadcaster;
        this.employeeService = employeeService;
        this.fileStorageService = fileStorageService;
        this.general = general;
    }

    @Transactional(readOnly = true)
    // @Cacheable(value = "verificationTasks", key = "#p0.id")
    public List<VerificationTaskView> listTasks(UserPrincipal actor) {
        boolean admin = isSuperAdmin(actor);
        List<VerificationTask> tasks = admin
                ? taskRepository.findAllByOrderByCreatedAtDesc()
                : taskRepository.findByAssignee_IdOrderByCreatedAtDesc(actor.getId());
        if (tasks.isEmpty()) {
            return List.of();
        }
        Map<String, List<VerificationTaskStateCount>> countsByTask = recordRepository
                .countByTaskIds(tasks.stream().map(VerificationTask::getId).toList())
                .stream()
                .collect(Collectors.groupingBy(VerificationTaskStateCount::taskId));
        return tasks.stream()
                .map(task -> toTaskViewFromCounts(task, countsByTask.getOrDefault(task.getId(), List.of())))
                .toList();
    }

    @Transactional(readOnly = true)
    @Cacheable(value = "verificationTaskOptions", key = "'active'")
    public VerificationTaskOptions getOptions(UserPrincipal actor) {
        requireSuperAdmin(actor);
        Instant now = Instant.now();

        List<EmployeeOption> employees = employeeRepository.findAll().stream()
                .filter(Employee::isEnabled)
                .filter(employee -> employee.getExpiresAt() != null && employee.getExpiresAt().isAfter(now))
                .filter(employee -> employee.getAllowedTabs() != null && employee.getAllowedTabs().contains("tasks"))
                .sorted(Comparator.comparing(
                        Employee::getName,
                        Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER)))
                .map(employee -> new EmployeeOption(employee.getId(), employee.getName(), employee.getEmail()))
                .toList();

        List<SchemeOption> schemes = schemeRepository.findAll().stream()
                .filter(scheme -> Boolean.TRUE.equals(scheme.getStatus()))
                .map(SchemeOption::toSchemeOption)
                .toList();

        List<String> categories = Arrays.stream(SchemeCategory.values())
                .map(Enum::name)
                .toList();

        return new VerificationTaskOptions(employees, schemes, categories);
    }

    @Transactional
    @CacheEvict(value = "verificationTasks", allEntries = true)
    public VerificationTaskView createTask(UserPrincipal actor, VerificationTaskRequest request) {
        requireSuperAdmin(actor);
        if (request == null || request.category() == null || request.scopeType() == null
                || blank(request.scopeValue()) || blank(request.assigneeId()) || blank(request.priority())
                || request.dueDate() == null || request.dueDate().isBefore(LocalDate.now())
                || blank(request.instructions()) || request.instructions().trim().length() > 4000) {
            throw badRequest("Complete all required task fields and use a valid due date.");
        }
        boolean depositTask = request.category() == VerificationTaskCategory.DAILY_DEPOSIT_PAYMENT_ENTRY_CHECK;
        if (depositTask
                && (request.depositFromDate() == null || request.depositToDate() == null
                        || request.depositFromDate().isAfter(request.depositToDate()))) {
            throw badRequest("Choose a valid daily-deposit date range.");
        }
        if (!depositTask && (request.depositFromDate() != null || request.depositToDate() != null)) {
            throw badRequest("A deposit date range is only valid for daily-deposit tasks.");
        }

        String priority = request.priority().trim().toUpperCase(Locale.ROOT);
        if (!PRIORITIES.contains(priority)) {
            throw badRequest("Select a valid priority.");
        }
        Employee assignee = employeeRepository.findById(request.assigneeId().trim())
                .filter(Employee::isEnabled)
                .filter(employee -> employee.getExpiresAt() != null && employee.getExpiresAt().isAfter(Instant.now()))
                .filter(employee -> employeeService.hasTabAccess(employee.getId(), "tasks"))
                .orElseThrow(() -> badRequest("Select an active employee with Tasks access."));

        String scopeValue = request.scopeValue().trim();
        String scopeLabel;
        if (request.scopeType() == VerificationTaskScopeType.SCHEME) {
            Scheme scheme = schemeRepository.findById(scopeValue)
                    .filter(item -> Boolean.TRUE.equals(item.getStatus()))
                    .orElseThrow(() -> badRequest("Select an active scheme."));
            scopeValue = scheme.getSchemeId();
            scopeLabel = scheme.getSchemeName();
        } else {
            List<String> validCategories = general.getDistinctSchemeCategories();
            if (!validCategories.contains(scopeValue)) {
                throw badRequest("Select a valid scheme category.");
            }
            scopeLabel = scopeValue;
        }
        List<UserScheme> enrollments = request.category() == VerificationTaskCategory.USER_SCHEME_ENROLLMENT_CHECK
                ? request.scopeType() == VerificationTaskScopeType.SCHEME
                        ? userSchemeRepository.findTaskEnrollmentsByScheme(scopeValue)
                        : userSchemeRepository.findTaskEnrollmentsByCategory(scopeValue)
                : List.of();
        List<DailyDepositTaskCandidate> deposits = depositTask
                ? request.scopeType() == VerificationTaskScopeType.SCHEME
                        ? userSchemeRepository.findTaskDepositsByScheme(
                                scopeValue, request.depositFromDate(), request.depositToDate())
                        : userSchemeRepository.findTaskDepositsByCategory(
                                scopeValue, request.depositFromDate(), request.depositToDate())
                : List.of();
        if (enrollments.isEmpty() && deposits.isEmpty()) {
            throw badRequest("No records are available in the selected scheme scope.");
        }

        VerificationTask task = new VerificationTask();
        task.setCategory(request.category()); //so we can set the category directly eg. USER_SCHEME_ENROLLMENT_CHECK or DAILY_DEPOSIT_PAYMENT_ENTRY_CHECK
        task.setScopeType(request.scopeType());// so we can set the scope type directly eg. SCHEME or CATEGORY
        task.setScopeValue(scopeValue);//we can set the scope value directly eg. schemeId or schemeCategory
        task.setScopeLabel(scopeLabel);// paticular scheme or category
        task.setDepositFromDate(request.depositFromDate());
        task.setDepositToDate(request.depositToDate());
        task.setAssignee(assignee);
        task.setPriority(priority);
        task.setDueDate(request.dueDate());
        task.setInstructions(request.instructions().trim());
        task.setCreatedBy(actor.getId());
        taskRepository.save(task);

        List<VerificationTaskRecord> records = new ArrayList<>();
        for (UserScheme enrollment : enrollments) {
            records.add(newRecord(task, VerificationRecordType.ENROLLMENT, enrollment.getUserSchemeId(),
                    enrollment.getUserSchemeId(), enrollment.getScheme()));
        }
        for (DailyDepositTaskCandidate deposit : deposits) {
            records.add(newRecord(task, VerificationRecordType.DEPOSIT,
                    deposit.depositId(),
                    deposit.userSchemeId(),
                    deposit.scheme()));
        }
        recordRepository.saveAll(records);
        sendNotification(assignee.getId(), ReceiverType.Employee, ActionType.TASK_ASSIGNED,
                "New verification task assigned",
                "A verification task for " + task.getScopeLabel() + " has been assigned to you.",
                "/dashboard?tab=tasks&task=" + task.getId());
        return toTaskView(task, records);
    }

    @Transactional
    @CacheEvict(value = "verificationTasks", allEntries = true)
    public VerificationTaskView updateTask(
            UserPrincipal actor, String taskId, VerificationTaskUpdateRequest request) {
        requireSuperAdmin(actor);
        if (request == null || blank(request.assigneeId()) || blank(request.priority())
                || request.dueDate() == null || blank(request.instructions())
                || request.instructions().trim().length() > 4000) {
            throw badRequest("Complete all required task fields and use valid values.");
        }

        String priority = request.priority().trim().toUpperCase(Locale.ROOT);
        if (!PRIORITIES.contains(priority)) {
            throw badRequest("Select a valid priority.");
        }
        VerificationTask task = taskRepository.findById(taskId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Task not found."));
        Employee assignee = employeeRepository.findById(request.assigneeId().trim())
                .filter(Employee::isEnabled)
                .filter(employee -> employee.getExpiresAt() != null && employee.getExpiresAt().isAfter(Instant.now()))
                .filter(employee -> employeeService.hasTabAccess(employee.getId(), "tasks"))
                .orElseThrow(() -> badRequest("Select an active employee with Tasks access."));
        boolean reassigned = !task.getAssignee().getId().equals(assignee.getId());

        task.setAssignee(assignee);
        task.setPriority(priority);
        task.setDueDate(request.dueDate());
        task.setInstructions(request.instructions().trim());
        taskRepository.save(task);

        if (reassigned) {
            sendNotification(assignee.getId(), ReceiverType.Employee, ActionType.TASK_ASSIGNED,
                    "Verification task updated",
                    "A verification task for " + task.getScopeLabel() + " has been assigned to you.",
                    "/dashboard?tab=tasks&task=" + task.getId());
        }
        return toTaskViewFromCounts(task, recordRepository.countByTaskIds(List.of(task.getId())));
    }

    @Transactional
    @CacheEvict(value = "verificationTasks", allEntries = true)
    public VerificationTaskView setTaskPaused(UserPrincipal actor, String taskId, boolean paused) {
        requireSuperAdmin(actor);
        VerificationTask task = taskRepository.findById(taskId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Task not found."));
        task.setPaused(paused);
        taskRepository.save(task);
        return toTaskViewFromCounts(task, recordRepository.countByTaskIds(List.of(task.getId())));
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void syncNewUserSchemeRecords(UserSchemeTaskSyncEvent event) {
        UserScheme userScheme = userSchemeRepository.findTaskEnrollmentsByIds(List.of(event.userSchemeId()))
                .stream()
                .findFirst()
                .orElse(null);
        if (userScheme == null || userScheme.getScheme() == null) {
            return;
        }

        Scheme scheme = userScheme.getScheme();
        List<VerificationTask> tasks = new ArrayList<>();
        tasks.addAll(taskRepository.findByCategory(VerificationTaskCategory.USER_SCHEME_ENROLLMENT_CHECK));
        tasks.addAll(taskRepository.findByCategory(VerificationTaskCategory.DAILY_DEPOSIT_PAYMENT_ENTRY_CHECK));

        for (VerificationTask task : tasks) {
            if (!matchesScope(task, scheme)) {
                continue;
            }

            List<VerificationTaskRecord> newRecords = new ArrayList<>();
            if (task.getCategory() == VerificationTaskCategory.USER_SCHEME_ENROLLMENT_CHECK) {
                if (!recordRepository.existsByTask_IdAndSourceTypeAndSourceRecordId(
                        task.getId(), VerificationRecordType.ENROLLMENT, userScheme.getUserSchemeId())) {
                    newRecords.add(newRecord(task, VerificationRecordType.ENROLLMENT,
                            userScheme.getUserSchemeId(), userScheme.getUserSchemeId(), scheme));
                }
            } else if (task.getCategory() == VerificationTaskCategory.DAILY_DEPOSIT_PAYMENT_ENTRY_CHECK) {
                if (task.getDepositFromDate() == null || task.getDepositToDate() == null) {
                    continue;
                }
                for (DailyDeposit deposit : userScheme.getDailyDepositLedger()) {
                    if (deposit.isAccepted()
                            && !deposit.getDepositDate().isBefore(task.getDepositFromDate())
                            && !deposit.getDepositDate().isAfter(task.getDepositToDate())
                            && !recordRepository.existsByTask_IdAndSourceTypeAndSourceRecordId(
                                    task.getId(), VerificationRecordType.DEPOSIT, deposit.getDepositId())) {
                        newRecords.add(newRecord(task, VerificationRecordType.DEPOSIT, deposit.getDepositId(),
                                userScheme.getUserSchemeId(), scheme));
                    }
                }
            }
            if (!newRecords.isEmpty()) {
                recordRepository.saveAll(newRecords);
                int addedCount = newRecords.size();
                sendNotification(task.getAssignee().getId(), ReceiverType.Employee, ActionType.TASK_RECORDS_ADDED,
                        "New records added to task",
                        addedCount + " new " + (addedCount == 1 ? "record was" : "records were")
                                + " added to the " + task.getScopeLabel() + " task.",
                        "/dashboard?tab=tasks&task=" + task.getId());
            }
        }
    }

    private boolean matchesScope(VerificationTask task, Scheme scheme) {
        return task.getScopeType() == VerificationTaskScopeType.SCHEME
                ? task.getScopeValue().equals(scheme.getSchemeId())
                : task.getScopeValue().equals(scheme.getSchemeCategory());
    }

    @Transactional(readOnly = true)
    public PagedResponse<VerificationTaskRecordView> getTaskRecords(
            UserPrincipal actor,
            String taskId,
            int page,
            int size,
            String search,
            String stateFilter) {
        VerificationTask task = requireTaskForActor(taskId, actor);
        if (page < 0 || size < 1 || size > 100 || page > Integer.MAX_VALUE / size) {
            throw badRequest("Choose a valid record page and page size (1–100).");
        }
        String normalizedSearch = search == null ? "" : search.trim();
        if (normalizedSearch.length() > 100) {
            throw badRequest("Record search must be 100 characters or fewer.");
        }
        VerificationRecordStatus state = null;
        boolean includeReverify = false;
        if (!blank(stateFilter)) {
            try {
                state = VerificationRecordStatus.valueOf(stateFilter.trim().toUpperCase(Locale.ROOT));
                includeReverify = state == VerificationRecordStatus.UNVERIFIED;
            } catch (IllegalArgumentException exception) {
                throw badRequest("Select a valid record status filter.");
            }
        }
        Page<VerificationTaskRecord> records = recordRepository.searchTaskRecords(
                task.getId(),
                normalizedSearch,
                state,
                includeReverify,
                PageRequest.of(page, size, Sort.by(
                        Sort.Order.asc("createdAt"),
                        Sort.Order.asc("id"))));
        Page<VerificationTaskRecordView> views = new PageImpl<>(
                toTaskRecordViews(records.getContent()),
                records.getPageable(),
                records.getTotalElements());
        return PagedResponse.from(views, page * size, size);
    }

    private List<VerificationTaskRecordView> toTaskRecordViews(List<VerificationTaskRecord> records) {
        if (records.isEmpty()) {
            return List.of();
        }
        Map<String, VerificationTaskRecordSource> sources = recordRepository
                .findTaskRecordSources(records.stream().map(VerificationTaskRecord::getId).toList())
                .stream()
                .collect(Collectors.toMap(VerificationTaskRecordSource::recordId, Function.identity()));
        return records.stream().map(record -> {
            VerificationTaskRecordSource source = sources.get(record.getId());
            if (source == null) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "An assigned source record is no longer available.");
            }
            if (record.getSourceType() == VerificationRecordType.ENROLLMENT) {
                return enrollmentView(record, source);
            }
            if (source.depositAmount() == null || source.accepted() == null) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "An assigned deposit record is no longer available.");
            }
            return depositView(record, source);
        }).toList();
    }

    @Transactional
    @CacheEvict(value = "verificationTasks", allEntries = true)
    public VerificationTaskRecordView verifyRecord(UserPrincipal actor, String taskId, String recordId) {
        requireEmployee(actor);
        VerificationTaskRecord record = requireRecordForAction(taskId, recordId, actor);
        requireTaskNotPaused(record);
        if (record.getState() != VerificationRecordStatus.UNVERIFIED
                && record.getState() != VerificationRecordStatus.REVERIFY) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This record is not awaiting verification.");
        }
        VerificationRecordStatus previousState = record.getState();
        record.setState(VerificationRecordStatus.VERIFIED);
        record.setUpdatedBy(actor.getId());
        recordRepository.save(record);
        audit(record, "VERIFIED", actor, null, null, Map.of("state", previousState.name()),
                Map.of("state", VerificationRecordStatus.VERIFIED.name()));
        return getTaskRecordView(actor, taskId, recordId);
    }

    @Transactional
    @CacheEvict(value = "verificationTasks", allEntries = true)
    public VerificationTaskRecordView flagRecord(
            UserPrincipal actor,
            String taskId,
            String recordId,
            VerificationFlagRequest request,
            MultipartFile proof) {
        requireEmployee(actor);
        VerificationTaskRecord record = requireRecordForAction(taskId, recordId, actor);
        requireTaskNotPaused(record);
        if (record.getState() != VerificationRecordStatus.UNVERIFIED
                && record.getState() != VerificationRecordStatus.REVERIFY) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This record is not awaiting verification.");
        }
        if (request == null || blank(request.reasonCode()) || blank(request.remarks())
                || request.remarks().trim().length() > 2000) {
            throw badRequest("Select a discrepancy reason and enter remarks.");
        }
        String reason = request.reasonCode().trim().toUpperCase(Locale.ROOT);
        Set<String> validReasons = record.getSourceType() == VerificationRecordType.ENROLLMENT
                ? ENROLLMENT_REASONS
                : DEPOSIT_REASONS;
        if (!validReasons.contains(reason)) {
            throw badRequest("Select a valid discrepancy reason for this record.");
        }
        String proofUrl = null;
        if (proof != null && !proof.isEmpty()) {
            if (proof.getSize() > 5 * 1024 * 1024
                    || proof.getContentType() == null
                    || !Set.of("image/png", "image/jpeg", "image/webp").contains(proof.getContentType())) {
                throw badRequest("Proof must be a PNG, JPEG, or WebP image no larger than 5 MB.");
            }
            proofUrl = fileStorageService.store(proof, "task-proofs/" + taskId);
        }
        VerificationRecordStatus previousState = record.getState();
        record.setState(VerificationRecordStatus.FLAGGED);
        VerificationTaskFlagDetails flagDetails = record.getFlagDetails();
        if (flagDetails == null) {
            flagDetails = new VerificationTaskFlagDetails();
            flagDetails.setTaskRecord(record);
            record.setFlagDetails(flagDetails);
        }
        flagDetails.setReasonCode(reason);
        flagDetails.setRemarks(request.remarks().trim());
        flagDetails.setProofUrl(proofUrl);
        record.setUpdatedBy(actor.getId());
        recordRepository.save(record);
        audit(record, "FLAGGED", actor, reason, request.remarks().trim(),
                Map.of("state", previousState.name()),
                Map.of("state", VerificationRecordStatus.FLAGGED.name(), "proofUrl", proofUrl == null ? "" : proofUrl));
        notifySuperAdmins(taskId, record);
        return getTaskRecordView(actor, taskId, recordId);
    }

    @Transactional
    @CacheEvict(value = "verificationTasks", allEntries = true)
    public VerificationTaskRecordView resolveRecord(
            UserPrincipal actor,
            String taskId,
            String recordId,
            VerificationResolutionRequest request) {
        requireSuperAdmin(actor);
        VerificationTaskRecord record = requireRecordForAction(taskId, recordId, actor);
        if (record.getState() != VerificationRecordStatus.FLAGGED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Only flagged records can be resolved.");
        }
        if (request == null || blank(request.decision()) || blank(request.remarks())
                || request.remarks().trim().length() > 2000) {
            throw badRequest("Choose a resolution and enter resolution remarks.");
        }
        String decision = request.decision().trim().toUpperCase(Locale.ROOT);
        if (!Set.of("RESOLVE", "RETURN", "REJECT").contains(decision)) {
            throw badRequest("Choose a valid resolution.");
        }
        if (decision.equals("REJECT") && record.getSourceType() != VerificationRecordType.DEPOSIT) {
            throw badRequest("Only deposit records can be rejected.");
        }
        if (request.correctedAmount() != null
                && (record.getSourceType() != VerificationRecordType.DEPOSIT
                        || request.correctedAmount().compareTo(BigDecimal.ZERO) <= 0
                        || request.correctedAmount().compareTo(DailyDeposit.MAX_PER_DAY) > 0
                        || request.correctedAmount().scale() > 2)) {
            throw badRequest(
                    "Corrected daily deposits must be positive, no greater than ₹2,000, and have at most two decimal places.");
        }
        if (!blank(request.correctedSchemeId()) && record.getSourceType() != VerificationRecordType.ENROLLMENT) {
            throw badRequest("A scheme remapping applies only to enrollment records.");
        }
        if (request.correctedAmount() != null && decision.equals("REJECT")) {
            throw badRequest("A rejected deposit cannot also have its amount adjusted.");
        }

        Map<String, Object> previous = new HashMap<>();
        Map<String, Object> updated = new HashMap<>();
        previous.put("state", record.getState().name());
        updated.put("decision", decision);
        updated.put("state", decision.equals("RETURN")
                ? VerificationRecordStatus.REVERIFY.name()
                : VerificationRecordStatus.RESOLVED.name());

        if (record.getSourceType() == VerificationRecordType.ENROLLMENT
                && !blank(request.correctedSchemeId())) {
            UserScheme enrollment = userSchemeRepository.findById(record.getSourceRecordId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT,
                            "The assigned enrollment record is no longer available."));
            Scheme correctedScheme = schemeRepository.findById(request.correctedSchemeId().trim())
                    .orElseThrow(() -> badRequest("Select a valid replacement scheme."));
            if (!record.getSnapshotCategory().equals(correctedScheme.getSchemeCategory())) {
                throw badRequest("The replacement scheme must be in the same assigned scheme category.");
            }
            previous.put("schemeId", enrollment.getScheme().getSchemeId());
            previous.put("schemeName", enrollment.getScheme().getSchemeName());
            enrollment.setScheme(correctedScheme);
            userSchemeRepository.save(enrollment);
            updated.put("schemeId", correctedScheme.getSchemeId());
            updated.put("schemeName", correctedScheme.getSchemeName());
        }

        if (record.getSourceType() == VerificationRecordType.DEPOSIT) {
            UserScheme userScheme = userSchemeRepository.findByUserSchemeIdForUpdate(record.getSourceParentId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT,
                            "The parent scheme record is no longer available."));
            DailyDeposit deposit = userScheme.getDailyDepositLedger().stream()
                    .filter(item -> item.getDepositId().equals(record.getSourceRecordId()))
                    .findFirst()
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT,
                            "The assigned daily deposit record is no longer available."));
            previous.put("amount", deposit.getDepositAmount());
            previous.put("sourceStatus", deposit.isAccepted() ? "ACCEPTED" : "REJECTED");
            if (request.correctedAmount() != null) {
                if (request.correctedAmount().compareTo(userScheme.getScheme().getMinimumAmount()) < 0) {
                    throw badRequest("The corrected deposit must meet the scheme minimum.");
                }
                deposit.setDepositAmount(request.correctedAmount().setScale(2, RoundingMode.UNNECESSARY));
                updated.put("amount", deposit.getDepositAmount());
            }
            if (decision.equals("REJECT")) {
                deposit.setAccepted(false);
                updated.put("sourceStatus", "REJECTED");
            }
            if (request.correctedAmount() != null) {
                ensureDailyDepositDailyLimit(userScheme);
            }
            userScheme.setPaidAmount(totalAcceptedDailyDeposits(userScheme));
            userSchemeRepository.save(userScheme);
        }

        record.setState(decision.equals("RETURN")
                ? VerificationRecordStatus.REVERIFY
                : VerificationRecordStatus.RESOLVED);
        record.setResolutionRemarks(request.remarks().trim());
        record.setUpdatedBy(actor.getId());
        recordRepository.save(record);
        VerificationTaskFlagDetails flagDetails = record.getFlagDetails();
        audit(record, "RESOLVED", actor, flagDetails == null ? null : flagDetails.getReasonCode(),
                request.remarks().trim(),
                previous, updated);
        notifyAssignee(record, decision);
        return getTaskRecordView(actor, taskId, recordId);
    }

    @Transactional(readOnly = true)
    public List<VerificationTaskNotificationView> getNotifications(UserPrincipal actor) {
        ReceiverType receiver = isSuperAdmin(actor) ? ReceiverType.Admin : ReceiverType.Employee;
        return notificationRepository.findByReceiverIdAndReceiverTypeAndActionTypeIn(
                actor.getId(), receiver,
                List.of(ActionType.TASK_ASSIGNED, ActionType.TASK_FLAGGED, ActionType.TASK_RESOLVED,
                        ActionType.TASK_RECORDS_ADDED),
                PageRequest.of(0, 30, Sort.by("createdAt").descending()))
                .getContent().stream()
                .map(VerificationTaskNotificationView::from)
                .toList();
    }

    @Transactional
    public void markNotificationRead(UserPrincipal actor, String notificationId) {
        ReceiverType receiver = isSuperAdmin(actor) ? ReceiverType.Admin : ReceiverType.Employee;
        Notification notification = notificationRepository.findById(notificationId)
                .filter(item -> item.getReceiverId().equals(actor.getId())
                        && item.getReceiverType() == receiver)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Notification not found."));
        notification.setRead(true);
        notificationRepository.save(notification);
    }

    private VerificationTaskRecordView getTaskRecordView(UserPrincipal actor, String taskId, String recordId) {
        requireTaskForActor(taskId, actor);
        VerificationTaskRecord record = recordRepository.findByIdAndTask_Id(recordId, taskId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Task record not found."));
        return toTaskRecordViews(List.of(record)).get(0);
    }

    private VerificationTask requireTaskForActor(String taskId, UserPrincipal actor) {
        VerificationTask task = taskRepository.findById(taskId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Task not found."));
        if (!isSuperAdmin(actor) && !task.getAssignee().getId().equals(actor.getId())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Task not found.");
        }
        return task;
    }

    private VerificationTaskRecord requireRecordForAction(String taskId, String recordId, UserPrincipal actor) {
        requireTaskForActor(taskId, actor);
        return recordRepository.findForUpdate(taskId, recordId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Task record not found."));
    }

    private void requireTaskNotPaused(VerificationTaskRecord record) {
        if (record.getTask().isPaused()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This task is paused.");
        }
    }

    private void requireSuperAdmin(UserPrincipal actor) {
        if (!isSuperAdmin(actor)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only Super Admins can manage task assignments.");
        }
    }

    private void requireEmployee(UserPrincipal actor) {
        if (isSuperAdmin(actor)
                || actor.getAuthorities().stream()
                        .noneMatch(authority -> authority.getAuthority().equals("ROLE_EMPLOYEE"))
                || !employeeService.hasTabAccess(actor.getId(), "tasks")) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Employee Tasks access is required.");
        }
    }

    private boolean isSuperAdmin(UserPrincipal actor) {
        return actor.getAuthorities().contains(new SimpleGrantedAuthority("ROLE_ADMIN"));
    }

    private VerificationTaskView toTaskView(VerificationTask task, List<VerificationTaskRecord> records) {
        long verified = records.stream()
                .filter(record -> record.getState() == VerificationRecordStatus.VERIFIED).count();
        long flagged = records.stream()
                .filter(record -> record.getState() == VerificationRecordStatus.FLAGGED).count();
        long pending = records.stream()
                .filter(record -> record.getState() == VerificationRecordStatus.UNVERIFIED
                        || record.getState() == VerificationRecordStatus.REVERIFY)
                .count();
        return VerificationTaskView.from(task, records.size(), verified, flagged, pending);
    }

    private VerificationTaskView toTaskViewFromCounts(VerificationTask task, List<VerificationTaskStateCount> counts) {
        long total = counts.stream().mapToLong(VerificationTaskStateCount::count).sum();
        long verified = countState(counts, VerificationRecordStatus.VERIFIED);
        long flagged = countState(counts, VerificationRecordStatus.FLAGGED);
        long pending = countState(counts, VerificationRecordStatus.UNVERIFIED)
                + countState(counts, VerificationRecordStatus.REVERIFY);
        return VerificationTaskView.from(task, total, verified, flagged, pending);
    }

    private long countState(List<VerificationTaskStateCount> counts, VerificationRecordStatus state) {
        return counts.stream()
                .filter(count -> count.state() == state)
                .mapToLong(VerificationTaskStateCount::count)
                .sum();
    }

    private VerificationTaskRecord newRecord(
            VerificationTask task,
            VerificationRecordType type,
            String sourceId,
            String sourceParentId,
            Scheme scheme) {
        VerificationTaskRecord record = new VerificationTaskRecord();
        record.setTask(task);
        record.setSourceType(type);
        record.setSourceRecordId(sourceId);
        record.setSourceParentId(sourceParentId);
        record.setSnapshotSchemeId(scheme.getSchemeId());
        record.setSnapshotSchemeName(scheme.getSchemeName());
        record.setSnapshotCategory(scheme.getSchemeCategory());
        record.setState(VerificationRecordStatus.UNVERIFIED);
        return record;
    }

    private VerificationTaskRecordView enrollmentView(
            VerificationTaskRecord record,
            VerificationTaskRecordSource source) {
        VerificationTaskFlagDetails flagDetails = record.getFlagDetails();
        return new VerificationTaskRecordView(
                record.getId(),
                record.getSourceType().name(),
                record.getSourceRecordId(),
                record.getState().name(),
                source.userId(),
                source.userName(),
                source.email(),
                source.phone(),
                record.getSnapshotSchemeId(),
                record.getSnapshotSchemeName(),
                record.getSnapshotCategory(),
                source.enrollmentDate(),
                source.depositAmount(),
                null,
                null,
                source.enrollmentDate(),
                null,
                null,
                source.enrollmentStatus() == null ? null : source.enrollmentStatus().name(),
                flagDetails == null ? null : flagDetails.getReasonCode(),
                flagDetails == null ? null : flagDetails.getRemarks(),
                record.getResolutionRemarks());
    }

    private VerificationTaskRecordView depositView(
            VerificationTaskRecord record,
            VerificationTaskRecordSource source) {
        VerificationTaskFlagDetails flagDetails = record.getFlagDetails();
        return new VerificationTaskRecordView(
                record.getId(),
                record.getSourceType().name(),
                record.getSourceRecordId(),
                record.getState().name(),
                source.userId(),
                source.userName(),
                source.email(),
                source.phone(),
                record.getSnapshotSchemeId(),
                record.getSnapshotSchemeName(),
                record.getSnapshotCategory(),
                null,
                source.depositAmount(),
                source.paymentMode(),
                source.transactionReference(),
                source.depositDate() == null ? null : source.depositDate().atStartOfDay(),
                source.paymentProofUrl(),
                flagDetails == null ? null : flagDetails.getProofUrl(),
                Boolean.TRUE.equals(source.accepted()) ? "ACCEPTED" : "REJECTED",
                flagDetails == null ? null : flagDetails.getReasonCode(),
                flagDetails == null ? null : flagDetails.getRemarks(),
                record.getResolutionRemarks());
    }

    private BigDecimal totalAcceptedDailyDeposits(UserScheme userScheme) {
        return userScheme.getDailyDepositLedger().stream()
                .filter(DailyDeposit::isAccepted)
                .map(DailyDeposit::getDepositAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private void ensureDailyDepositDailyLimit(UserScheme userScheme) {
        Map<LocalDate, BigDecimal> totalsByDate = new HashMap<>();
        for (DailyDeposit deposit : userScheme.getDailyDepositLedger()) {
            if (deposit.isAccepted()) {
                BigDecimal total = totalsByDate.merge(
                        deposit.getDepositDate(), deposit.getDepositAmount(), BigDecimal::add);
                if (total.compareTo(DailyDeposit.MAX_PER_DAY) > 0) {
                    throw badRequest("Corrected deposits cannot exceed ₹2,000 for a calendar day.");
                }
            }
        }
    }

    private void audit(
            VerificationTaskRecord record,
            String action,
            UserPrincipal actor,
            String reason,
            String remarks,
            Map<String, ?> previous,
            Map<String, ?> updated) {
        VerificationTaskAudit audit = new VerificationTaskAudit();
        audit.setTaskId(record.getTask().getId());
        audit.setTaskRecordId(record.getId());
        audit.setActionType(action);
        audit.setPerformedBy(actor.getId());
        audit.setRole(isSuperAdmin(actor) ? "SUPER_ADMIN" : "EMPLOYEE");
        audit.setReasonCode(reason);
        audit.setRemarks(remarks);
        audit.setPreviousValue(toJson(previous));
        audit.setUpdatedValue(toJson(updated));
        auditRepository.save(audit);
    }

    private String toJson(Map<String, ?> values) {
        return values.entrySet().stream()
                .map(entry -> quoteJson(entry.getKey()) + ":" + jsonValue(entry.getValue()))
                .collect(Collectors.joining(",", "{", "}"));
    }

    private String jsonValue(Object value) {
        return value instanceof Number || value instanceof Boolean
                ? value.toString()
                : quoteJson(String.valueOf(value));
    }

    private String quoteJson(String value) {
        StringBuilder escaped = new StringBuilder("\"");
        for (char character : value.toCharArray()) {
            switch (character) {
                case '"' -> escaped.append("\\\"");
                case '\\' -> escaped.append("\\\\");
                case '\b' -> escaped.append("\\b");
                case '\f' -> escaped.append("\\f");
                case '\n' -> escaped.append("\\n");
                case '\r' -> escaped.append("\\r");
                case '\t' -> escaped.append("\\t");
                default -> {
                    if (character < 0x20) {
                        escaped.append(String.format("\\u%04x", (int) character));
                    } else {
                        escaped.append(character);
                    }
                }
            }
        }
        return escaped.append('"').toString();
    }

    private void notifySuperAdmins(String taskId, VerificationTaskRecord record) {
        VerificationTask task = record.getTask();
        List<User> admins = userRepository.findByActiveAndRole(true, User.Role.ADMIN);
        for (User admin : admins) {
            sendNotification(admin.getId(), ReceiverType.Admin, ActionType.TASK_FLAGGED,
                    "Task discrepancy flagged",
                    task.getAssignee().getName() + " flagged a "
                            + record.getSourceType().name().toLowerCase(Locale.ROOT)
                            + " in " + task.getScopeLabel() + ".",
                    "/dashboard?tab=tasks&task=" + taskId);
        }
    }

    private void notifyAssignee(VerificationTaskRecord record, String decision) {
        String message = decision.equals("RETURN")
                ? "A flagged task record was returned for re-verification."
                : decision.equals("REJECT")
                        ? "A flagged deposit was rejected by Super Admin."
                        : "A flagged task record was resolved by Super Admin.";
        sendNotification(record.getTask().getAssignee().getId(), ReceiverType.Employee,
                ActionType.TASK_RESOLVED, "Task record reviewed", message,
                "/dashboard?tab=tasks&task=" + record.getTask().getId());
    }

    private void sendNotification(
            String receiverId,
            ReceiverType receiverType,
            ActionType actionType,
            String title,
            String message,
            String url) {
        Notification notification = new Notification();
        notification.setReceiverId(receiverId);
        notification.setReceiverType(receiverType);
        notification.setTitle(title);
        notification.setMessage(message);
        notification.setNotificationType(actionType == ActionType.TASK_FLAGGED
                ? NotificationType.WARNING
                : NotificationType.SUCCESS);
        notification.setActionType(actionType);
        notification.setActionUrl(url);
        notification.setRead(false);
        notificationRepository.save(notification);
        notificationBroadcaster.sendToReceiver(receiverType, receiverId, notification);
    }

    private static boolean blank(String value) {
        return value == null || value.isBlank();
    }

    private static ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}
