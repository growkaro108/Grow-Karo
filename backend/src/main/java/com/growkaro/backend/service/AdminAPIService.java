package com.growkaro.backend.service;

import com.growkaro.backend.repository.ReedemLedgerRepository;
import java.math.BigDecimal;
import java.security.SecureRandom;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;
import java.util.function.Function;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageOutputStream;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.rendering.ImageType;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.history.Revisions;
import org.springframework.stereotype.Service;
import org.springframework.transaction.IllegalTransactionStateException;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.interceptor.TransactionAspectSupport;
import org.springframework.web.multipart.MultipartFile;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.lang.management.ManagementFactory;
import java.lang.management.MemoryUsage;
import java.nio.charset.StandardCharsets;

import com.growkaro.backend.DRO.UserRegister;
import com.growkaro.backend.entity.BankDetails;
import com.growkaro.backend.entity.Guardian;
import com.growkaro.backend.DRO.AddRemitter;
import com.growkaro.backend.DRO.AdminUserProfileUpdateRequest;
import com.growkaro.backend.DRO.DailyDepositRequest;
import com.growkaro.backend.DRO.ManualUserScheme;
import com.growkaro.backend.DRO.MaturitySettlementRequest;
import com.growkaro.backend.DRO.NewNominee;
import com.growkaro.backend.DRO.ReceiveSchemeData;
import com.growkaro.backend.DRO.SipInstallmentRequest;
import com.growkaro.backend.DRO.UserSchemeDetailsUpdateRequest;
import com.growkaro.backend.DRO.UserSchemeLedgerUpdateRequest;
import com.growkaro.backend.DRO.UserSchemeProfitLedgerRequest;
import com.growkaro.backend.DRO.UserSchemeReedemLedgerRequest;
import com.growkaro.backend.DTO.AddedRemitter;
import com.growkaro.backend.DTO.AdminTransactionResponse;
import com.growkaro.backend.DTO.AdminUser;
import com.growkaro.backend.DTO.ApiRequestMetrics;
import com.growkaro.backend.DTO.IssueResponse;
import com.growkaro.backend.DTO.NearMaturityUserSchemeResponse;
import com.growkaro.backend.DTO.NomineeResponse;
import com.growkaro.backend.DTO.PagedResponse;
import com.growkaro.backend.DTO.PensionProfitDueResponse;
import com.growkaro.backend.DTO.RemitterResponse;
import com.growkaro.backend.DTO.SchemeAuditProjection;
import com.growkaro.backend.DTO.SchemeResponse;
import com.growkaro.backend.DTO.SchemeUpdateHistory;
import com.growkaro.backend.DTO.SearchUser;
import com.growkaro.backend.DTO.UserFullDetails;
import com.growkaro.backend.DTO.UserRequest;
import com.growkaro.backend.DTO.UserSchemeResponse;
import com.growkaro.backend.common.General;
import com.growkaro.backend.common.GlobalExceptionHandler.DuplicateResourceException;
import com.growkaro.backend.entity.Notification;
import com.growkaro.backend.entity.DailyDeposit;
import com.growkaro.backend.entity.Remitter;
import com.growkaro.backend.entity.Reply;
import com.growkaro.backend.entity.Scheme;
import com.growkaro.backend.entity.SipInstallment;
import com.growkaro.backend.entity.SupportIssue;
import com.growkaro.backend.entity.Transaction;
import com.growkaro.backend.entity.User;
import com.growkaro.backend.entity.UserScheme;
import com.growkaro.backend.entity.UserSchemeProfitLedger;
import com.growkaro.backend.entity.UserSchemeReedemLedger;
import com.growkaro.backend.entity.Nominee;
import com.growkaro.backend.entity.Notification.ReceiverType;
import com.growkaro.backend.entity.NotificationContentBuilder.EssentialActionType;
import com.growkaro.backend.entity.SupportIssue.Status;
import com.growkaro.backend.entity.Transaction.TransactionStatus;
import com.growkaro.backend.entity.Transaction.TransactionType;
import com.growkaro.backend.entity.User.Role;
import com.growkaro.backend.entity.UserSchemeReedemLedger.RedeemType;
import com.growkaro.backend.entity.UserSchemeReedemLedger.ReedeemStatus;
import com.growkaro.backend.enums.ActivityType;
import com.growkaro.backend.enums.UserSchemeStatus;
import com.growkaro.backend.enums.WithdrawalStatus;
import com.growkaro.backend.repository.ActivityLogRepository;
import com.growkaro.backend.repository.NomineeRepository;
import com.growkaro.backend.repository.NotificationRepository;
import com.growkaro.backend.repository.ProfitLedgerRepository;
import com.growkaro.backend.repository.RemitterRepository;
import com.growkaro.backend.repository.SchemeAuditRepository;
import com.growkaro.backend.repository.SchemeRepository;
import com.growkaro.backend.repository.SupportIssueRepository;
import com.growkaro.backend.repository.TransactionRepository;
import com.growkaro.backend.repository.UserRepository;
import com.growkaro.backend.repository.UserSchemeRepository;
import com.zaxxer.hikari.HikariDataSource;
import com.zaxxer.hikari.HikariPoolMXBean;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
public class AdminAPIService {

    private final ReedemLedgerRepository reedemLedgerRepository;
    private final ProfitLedgerRepository profitLedgerRepository;

    private static final int DEFAULT_PAGE_SIZE = 20;
    private static final float PDF_PREVIEW_MAX_DIMENSION_PIXELS = 700f;
    private static final long MAX_PDF_SIZE_BYTES = 2L * 1024 * 1024;
    private static final float WEBP_QUALITY = 0.85f;
    private static final ZoneId IST = ZoneId.of("Asia/Kolkata");
    private static final long MAX_SETTLEMENT_PROOF_BYTES = 3L * 1024 * 1024;
    private static final Set<String> SETTLEMENT_PROOF_TYPES = Set.of(
            "image/jpeg", "image/png", "image/webp", "application/pdf");
    private static final Set<String> SETTLEMENT_PAYMENT_MODES = Set.of(
            "BANK_TRANSFER", "UPI", "CASH");
    private static final BigDecimal MAX_DAILY_SIP_DEPOSIT = BigDecimal.valueOf(2000);

    // one time only ek hi thread ko pdf render karne do, baki wait karein
    private final Semaphore pdfRenderPermits = new Semaphore(1);

    private final UserRepository userRepository;
    private final RemitterRepository remitterRepository;
    private final TransactionRepository transactionRepository;
    private final SupportIssueRepository supportIssueRepository;
    private final SchemeRepository schemeRepository;
    private final UserSchemeRepository userSchemeRepository;
    private final ApiService apiService;
    private final ActivityLogService activityLogService;
    private final LocalFileStorageService localFileStorageService;
    private final ActivityLogRepository activityLogRepository;
    private final NotificationRepository notificationRepository;
    private final General general;
    private final CrucialNotificationService crucialNotificationService;
    private final EmailService emailService;
    private final TransactionService transactionService;
    private final NomineeRepository nomineeRepository;
    private final SchemeAuditRepository schemeAuditRepository;
    private final HikariDataSource dataSource;
    private final ApiRequestMetrics apiRequestMetrics;
    @PersistenceContext
    private EntityManager entityManager;

    public AdminAPIService(ReedemLedgerRepository reedemLedgerRepository,
            ProfitLedgerRepository profitLedgerRepository, UserRepository userRepository,
            RemitterRepository remitterRepository, TransactionRepository transactionRepository,
            SupportIssueRepository supportIssueRepository, SchemeRepository schemeRepository,
            UserSchemeRepository userSchemeRepository, ApiService apiService, ActivityLogService activityLogService,
            LocalFileStorageService localFileStorageService, ActivityLogRepository activityLogRepository,
            NotificationRepository notificationRepository, General general,
            CrucialNotificationService crucialNotificationService, EmailService emailService,
            TransactionService transactionService, NomineeRepository nomineeRepository,
            SchemeAuditRepository schemeAuditRepository, EntityManager entityManager, HikariDataSource dataSource,
            ApiRequestMetrics apiRequestMetrics) {
        this.reedemLedgerRepository = reedemLedgerRepository;
        this.profitLedgerRepository = profitLedgerRepository;
        this.userRepository = userRepository;
        this.remitterRepository = remitterRepository;
        this.transactionRepository = transactionRepository;
        this.supportIssueRepository = supportIssueRepository;
        this.schemeRepository = schemeRepository;
        this.userSchemeRepository = userSchemeRepository;
        this.apiService = apiService;
        this.activityLogService = activityLogService;
        this.localFileStorageService = localFileStorageService;
        this.activityLogRepository = activityLogRepository;
        this.notificationRepository = notificationRepository;
        this.general = general;
        this.crucialNotificationService = crucialNotificationService;
        this.emailService = emailService;
        this.transactionService = transactionService;
        this.nomineeRepository = nomineeRepository;
        this.entityManager = entityManager;
        this.schemeAuditRepository = schemeAuditRepository;
        this.dataSource = dataSource;
        this.apiRequestMetrics = apiRequestMetrics;
    }

    // create a new scheme
    @Caching(evict = {
            @CacheEvict(value = "allSchemes", allEntries = true),
            @CacheEvict(value = "schemeAudit", allEntries = true),
            @CacheEvict(cacheNames = "verificationTaskOptions", allEntries = true),
            @CacheEvict(value = "schemeUpdateHistory", allEntries = true),
            @CacheEvict(value = "distinctSchemeCategories", allEntries = true)
    })
    public boolean createScheme(ReceiveSchemeData schemeData) {
        if (!general.isValidSchemeData(schemeData)) {
            log.error("not valid scheme data");
            return false;
        }
        Scheme scheme = general.toScheme(schemeData);
        try {
            schemeRepository.save(scheme);
            // notify all user and admin by notification
            // List<String> userEmails = userRepository.findEmailOfUsersWantSchemeAlerts();
            // emailService.notifyAllUsers(userEmails, scheme); //some email issue
            return true;
        } catch (Exception e) {
            log.error("error in creating scheme because of {}", e.getMessage(), e);
            // System.out.println("error in creating scheme because of " + e.getMessage());
            return false;
        }
    }

    // @Cacheable(value = "allSchemes", key = "#viewType")
    public List<SchemeResponse> getAllSchemes(String viewType) {
        try {
            boolean admin = "admin".equalsIgnoreCase(viewType);
            boolean userManagement = "userManagement".equalsIgnoreCase(viewType);
            if (!"public".equalsIgnoreCase(viewType) && !"userManagement".equalsIgnoreCase(viewType)
                    && !"admin".equalsIgnoreCase(viewType)) {
                log.error("Invalid viewType: {}", viewType);
                return Collections.emptyList();
            }
            return schemeRepository.findAll().stream()
                    .filter(scheme -> (admin) || Boolean.TRUE.equals(scheme.getStatus()))
                    // Sort by updated date descending, nulls last (to avoid
                    // NullPointerException)

                    .sorted(Comparator.comparing(Scheme::getUpdatedAt, Comparator.nullsLast(Comparator.reverseOrder())))
                    .map(s -> SchemeResponse.fromEntity(s, viewType))
                    .toList();
        } catch (Exception e) {
            log.error("Error fetching all schemes: {}", e.getMessage(), e);
            return Collections.emptyList();
        }
    }

    // Update the scheme
    @Transactional
    @Caching(evict = {
            @CacheEvict(cacheNames = "allSchemes", allEntries = true),
            @CacheEvict(cacheNames = "schemeAudit", allEntries = true),
            @CacheEvict(cacheNames = "verificationTaskOptions", allEntries = true),
            @CacheEvict(cacheNames = "schemeUpdateHistory", key = "#id", condition = "#id != null && !#id.isBlank()"),
            @CacheEvict(cacheNames = "distinctSchemeCategories", allEntries = true)
    })
    public List<SchemeResponse> updateScheme(String id, ReceiveSchemeData receiveData) {
        if (id == null || id.isBlank() || receiveData == null) {
            log.error("Invalid scheme ID or receiveData: id={}, receiveData={}", id, receiveData);
            return null;
        }
        if (!general.isValidSchemeData(receiveData)) {
            log.error("Invalid scheme data provided for update: {}", receiveData);
            return null;
        }

        try {
            Scheme existingSchemeData = schemeRepository.findById(id).orElse(null);
            if (existingSchemeData == null) {
                log.error("Scheme with ID {} not found for update", id);
                return null;
            }

            general.applyIfChanged(receiveData.schemeName(),
                    existingSchemeData.getSchemeName(),
                    existingSchemeData::setSchemeName);
            general.applyIfChanged(receiveData.schemeCategory(),
                    existingSchemeData.getSchemeCategory(),
                    existingSchemeData::setSchemeCategory);
            general.applyIfChanged(receiveData.schemeDetails(),
                    existingSchemeData.getSchemeDetails(),
                    existingSchemeData::setSchemeDetails);
            general.applyIfChanged(receiveData.payoutFrequency(),
                    existingSchemeData.getPayoutFrequency(),
                    existingSchemeData::setPayoutFrequency);
            general.applyIfChanged(receiveData.tenure(), existingSchemeData.getTenure(),
                    existingSchemeData::setTenure);

            general.applyIfChanged(receiveData.maximumAmount(), existingSchemeData.getMaximumAmount(),
                    existingSchemeData::setMaximumAmount);
            general.applyIfChanged(receiveData.minimumAmount(), existingSchemeData.getMinimumAmount(),
                    existingSchemeData::setMinimumAmount);

            general.applyIfChanged(receiveData.profitPercentage(),
                    existingSchemeData.getProfitPercentage(),
                    existingSchemeData::setProfitPercentage);
            general.applyIfChanged(receiveData.status(), existingSchemeData.getStatus(),
                    existingSchemeData::setStatus);
            general.applyIfChanged(receiveData.startDate(),
                    existingSchemeData.getStartDate(),
                    existingSchemeData::setStartDate);
            general.applyIfChanged(receiveData.endDate(),
                    existingSchemeData.getEndDate(),
                    existingSchemeData::setEndDate);
            general.applyIfChanged(receiveData.maxInvestorsAllowed(),
                    existingSchemeData.getMaxInvestorsAllowed(),
                    existingSchemeData::setMaxInvestorsAllowed);
            general.applyIfChanged(receiveData.planType(),
                    existingSchemeData.getPlanType(),
                    existingSchemeData::setPlanType);
            general.applyIfChanged(receiveData.tenureMonths(),
                    existingSchemeData.getTenureMonths(),
                    existingSchemeData::setTenureMonths);
            general.applyIfChanged(receiveData.sipFrequency(),
                    existingSchemeData.getSipFrequency(),
                    existingSchemeData::setSipFrequency);
            general.applyIfChanged(receiveData.sipAmount(),
                    existingSchemeData.getSipAmount(),
                    existingSchemeData::setSipAmount);
            // general.applyIfChanged(receiveData.sipAmount(),
            // existingSchemeData.getSipAmount(),
            // existingSchemeData::setSipAmount);
            // general.applyIfChanged(receiveData.sipDay(),
            // existingSchemeData.getSipDay(),
            // existingSchemeData::setSipDay);

            List<String> newTerms = receiveData.terms();
            if (!existingSchemeData.getTerms().equals(newTerms)) {
                existingSchemeData.getTerms().clear();
                existingSchemeData.getTerms().addAll(newTerms);
            }
            existingSchemeData.setUpdatedBy(general.adminName());

            schemeRepository.save(existingSchemeData);
            return getAllSchemes("public");
        } catch (Exception e) {
            log.error("error in updating scheme", e.getMessage());
            return null;
        }
    }

    @Caching(evict = {
            @CacheEvict(value = "allSchemes", allEntries = true),
            @CacheEvict(value = "verificationTaskOptions", allEntries = true),
            @CacheEvict(value = "schemeAudit", allEntries = true),
            @CacheEvict(value = "schemeUpdateHistory", allEntries = true),
            @CacheEvict(value = "distinctSchemeCategories", allEntries = true)

    })
    public boolean removeScheme(String id) {
        try {
            schemeRepository.deleteById(id);
            return true;
        } catch (Exception e) {
            log.error("error in removing scheme", e.getMessage());
            return false;
        }
    }

    public Map<String, Object> getAllUsersRequests(int pageNumber, int pageSize, String status, String query) {
        try {
            if (!Set.of("all", "pending", "approved", "notApproved").contains(status)) {
                return general.response("error", "Invalid enrollment status", null);
            }

            Page<UserScheme> requestPage = userSchemeRepository.findEnrollmentRequests(
                    status,
                    query == null ? "" : query.trim(),
                    PageRequest.of(pageNumber - 1, pageSize));
            List<UserRequest> userSchemes = requestPage.getContent().stream().map(general::toUserRequest).toList();

            Map<String, Object> data = new LinkedHashMap<>();
            data.put("content", userSchemes);
            data.put("totalElements", requestPage.getTotalElements());
            data.put("totalPages", requestPage.getTotalPages());
            data.put("page", pageNumber);
            data.put("size", pageSize);
            data.put("counts", Map.of(
                    "all", userSchemeRepository.count(),
                    "pending", userSchemeRepository.countPendingEnrollmentRequests(),
                    "approved", userSchemeRepository.countApprovedEnrollmentRequests(),
                    "notApproved", userSchemeRepository.countEnrollmentRequestsWithoutBond()));
            return general.response("success", "Enrollment requests fetched", data);
        } catch (Exception e) {
            log.error("Error in getting user requests", e);
            return general.response("error", "Error in getting user requests", null);
        }
    }

    @Caching(evict = {
            @CacheEvict(value = "overviewStats", key = "'adminOverview'"),
            @CacheEvict(value = "userPortfolio", key = "#p0.userId()")
    })
    @Transactional
    public Map<String, Object> addManualUserScheme(ManualUserScheme request) {
        if (request == null || isInvalidBaseRequest(request)) {
            return general.response("error", "Invalid scheme details", null);
        }

        try {
            // 1. Lightweight exists check
            boolean nomineeExists = nomineeRepository.existsByNomineeIdAndUser_Id(
                    request.nomineeId(), request.userId());
            if (!nomineeExists) {
                return general.response("error", "User, scheme, or nominee invalid", null);
            }

            // 2. Fetch Scheme
            Scheme scheme = schemeRepository.findById(request.schemeId()).orElse(null);
            if (scheme == null) {
                return general.response("error", "Scheme not found", null);
            }

            // 3. Dispatch based on Plan Type
            String planType = scheme.getPlanType() != null ? scheme.getPlanType().toUpperCase() : "FD";

            switch (planType) {
                case "PENSION":
                    return addPensionScheme(request, scheme);
                case "DAILY_DEPOSIT":
                    return addDailyDepositScheme(request, scheme);
                case "SIP":
                    if ("DAILY".equalsIgnoreCase(scheme.getSipFrequency())) {
                        return general.response("error",
                                "Daily SIP enrollment has been retired. Use a Daily Deposit plan.",
                                null);
                    }
                    return addSipScheme(request, scheme);
                case "FD":
                default:
                    return addFdScheme(request, scheme);
            }

        } catch (Exception e) {
            log.error("Error adding manual scheme for user {}", request.userId(), e);
            TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
            return general.response("error", "Could not add scheme to user", null);
        }
    }

    private boolean isInvalidBaseRequest(ManualUserScheme request) {
        return request.userId() == null || request.userId().isBlank()
                || request.schemeId() == null || request.schemeId().isBlank()
                || request.nomineeId() == null || request.nomineeId().isBlank()
                || request.paidDate() == null || request.profitLedger() == null || request.reedemLedger() == null
                || (request.maturityDate() != null && request.maturityDate().isBefore(request.paidDate()));
    }

    private UserSchemeStatus determineStatus(LocalDate maturityDate) {
        LocalDate today = general.getCurrentDate();
        if (maturityDate.isEqual(today)
                || (maturityDate.isAfter(today.minusDays(15)) && maturityDate.isBefore(today))) {
            return UserSchemeStatus.MATURED;
        } else if (maturityDate.isBefore(today.minusDays(15))) {
            return UserSchemeStatus.WITHDRAWN;
        } else {
            return UserSchemeStatus.ACTIVE;
        }
    }

    private UserScheme createBaseUserScheme(User userRef, Scheme scheme, Nominee nomineeRef,
            LocalDateTime enrollmentDate, LocalDate paidDate,
            LocalDate maturityDate) {
        UserScheme userScheme = new UserScheme();
        userScheme.setRequestDate(enrollmentDate);
        userScheme.setUser(userRef);
        userScheme.setScheme(scheme);
        userScheme.setNominee(nomineeRef);
        userScheme.setIsApproved(true);
        userScheme.setAmountFrom("general");
        userScheme.setSubmitTo("general");
        userScheme.setEnrollmentDate(enrollmentDate);
        userScheme.setPaidDate(paidDate);
        userScheme.setMaturityDate(maturityDate);
        userScheme.setStatus(determineStatus(maturityDate));
        return userScheme;
    }

    private Map<String, Object> addFdScheme(ManualUserScheme request, Scheme scheme) {
        if (request.paidAmount() == null || request.paidAmount().signum() <= 0) {
            return general.response("error", "Invalid paid amount", null);
        }
        if (request.maturityDate() != null && request.maturityDate().isBefore(request.paidDate())) {
            return general.response("error", "Maturity date cannot be before paid date", null);
        }
        boolean isMonthlyFd = isMonthlyFd(scheme);
        if (isMonthlyFd && (!isValidPensionTerms(request.profitPercentage(), request.tenureMonths())
                || !request.paidDate().plusMonths(request.tenureMonths()).equals(request.maturityDate()))) {
            return general.response("error", "Monthly FD requires a valid rate, term, and matching maturity date",
                    null);
        }

        User userRef = userRepository.getReferenceById(request.userId());
        Nominee nomineeRef = nomineeRepository.getReferenceById(request.nomineeId());

        LocalDate today = LocalDate.now(IST);
        LocalDateTime enrollmentDate = LocalDateTime.of(request.paidDate(), LocalTime.now(IST));
        LocalDate maturityDate = (request.maturityDate() == null)
                ? general.calculateMaturityDate(enrollmentDate, scheme.getTenure())
                : request.maturityDate();

        UserScheme userScheme = createBaseUserScheme(userRef, scheme, nomineeRef, enrollmentDate, request.paidDate(),
                maturityDate);
        userScheme.setPaidAmount(request.paidAmount());
        if (isMonthlyFd) {
            userScheme.setContractTotalInterestPercentage(request.profitPercentage());
            userScheme.setContractTenureDays(request.tenureMonths());
        }

        replaceLedgers(userScheme, request.profitLedger(), request.reedemLedger());

        userScheme = general.settingNextPayoutDate(userScheme);

        userSchemeRepository.saveAndFlush(general.settingUserSchemeStatus(userScheme, today, maturityDate));

        return general.response("success", "FD scheme added to user successfully",
                UserSchemeResponse.toUserSchemeResponse(userScheme));
    }

    private Map<String, Object> addDailyDepositScheme(ManualUserScheme request, Scheme scheme) {
        LocalDateTime enrollmentDate = LocalDateTime.of(request.paidDate(), LocalTime.now(IST));
        LocalDate maturityDate = request.paidDate().plusMonths(scheme.getTenureMonths());
        if (request.maturityDate() != null && !request.maturityDate().equals(maturityDate)) {
            return general.response("error", "Daily Deposit maturity date must match the scheme term", null);
        }
        if (!isValidDailyDepositLedger(
                request.dailyDepositLedger(), scheme, request.paidDate(), maturityDate)) {
            return general.response("error", "Daily deposits must fall within the bond term", null);
        }

        User userRef = userRepository.getReferenceById(request.userId());
        Nominee nomineeRef = nomineeRepository.getReferenceById(request.nomineeId());
        UserScheme userScheme = createBaseUserScheme(
                userRef, scheme, nomineeRef, enrollmentDate, request.paidDate(), maturityDate);
        replaceLedgers(userScheme, request.profitLedger(), request.reedemLedger());
        replaceDailyDepositLedger(userScheme, request.dailyDepositLedger());
        userScheme.setPaidAmount(totalDailyDeposit(request.dailyDepositLedger()));
        userScheme.setNextPayoutDate(null);
        userSchemeRepository.save(userScheme);

        return general.response("success", "Daily Deposit scheme added to user successfully",
                UserSchemeResponse.toUserSchemeResponse(userScheme));
    }

    private Map<String, Object> addPensionScheme(ManualUserScheme request, Scheme scheme) {
        if (!isValidPensionTerms(request.profitPercentage(), request.tenureMonths())) {
            return general.response("error", "Pension bonds require a valid monthly interest rate and term", null);
        }
        if (request.maturityDate() != null
                && !request.paidDate().plusMonths(request.tenureMonths()).equals(request.maturityDate())) {
            return general.response("error", "Pension maturity date must match the contracted term", null);
        }
        if (request.paidAmount() == null || request.paidAmount().signum() < 0) {
            return general.response("error", "Invalid paid amount", null);
        }

        User userRef = userRepository.getReferenceById(request.userId());
        Nominee nomineeRef = nomineeRepository.getReferenceById(request.nomineeId());

        LocalDateTime enrollmentDate = LocalDateTime.of(request.paidDate(), LocalTime.now(IST));
        LocalDate maturityDate = request.maturityDate() != null
                ? request.maturityDate()
                : request.paidDate().plusMonths(request.tenureMonths());

        UserScheme userScheme = createBaseUserScheme(userRef, scheme, nomineeRef, enrollmentDate, request.paidDate(),
                maturityDate);
        userScheme.setPaidAmount(request.paidAmount());
        userScheme.setContractTotalInterestPercentage(request.profitPercentage());
        userScheme.setContractTenureDays(request.tenureMonths());

        replaceLedgers(userScheme, request.profitLedger(), request.reedemLedger());
        replacePensionInterestSchedule(userScheme, request.paidDate());

        userScheme.setNextPayoutDate(null);

        userSchemeRepository.save(userScheme);

        return general.response("success", "Pension scheme added to user successfully",
                UserSchemeResponse.toUserSchemeResponse(userScheme));
    }

    private Map<String, Object> addSipScheme(ManualUserScheme request, Scheme scheme) {
        if (!isValidSipLedger(request.sipLedger(), scheme)) {
            // System.out.println(request.sipLedger().toString());
            return general.response("error", "Invalid SIP installment schedule", null);
        }

        LocalDateTime enrollmentDate = LocalDateTime.of(request.paidDate(), LocalTime.now(IST));
        LocalDate maturityDate = (request.maturityDate() == null)
                ? general.calculateMaturityDate(enrollmentDate, scheme.getTenure())
                : request.maturityDate();

        if ("DAILY".equalsIgnoreCase(scheme.getSipFrequency())
                && !areDailyPaymentsWithinTerm(request.sipLedger(), request.paidDate(), maturityDate)) {
            return general.response("error", "Daily payment dates must fall within the bond term", null);
        }

        User userRef = userRepository.getReferenceById(request.userId());
        Nominee nomineeRef = nomineeRepository.getReferenceById(request.nomineeId());

        UserScheme userScheme = createBaseUserScheme(userRef, scheme, nomineeRef, enrollmentDate, request.paidDate(),
                maturityDate);
        userScheme.setPaidAmount(totalSipPaid(request.sipLedger()));

        replaceLedgers(userScheme, request.profitLedger(), request.reedemLedger());
        replaceSipLedger(userScheme, request.sipLedger());

        userScheme.setNextPayoutDate(general.calculateNextPayoutDate(
                enrollmentDate, scheme.getPayoutFrequency(), scheme.getTenure()));

        userSchemeRepository.save(userScheme);

        return general.response("success", "SIP scheme added to user successfully",
                UserSchemeResponse.toUserSchemeResponse(userScheme));
    }

    @Transactional(readOnly = true)
    public List<NomineeResponse> getUserNominees(String userId) {
        User user = userRepository.findById(userId).orElse(null);
        return user == null ? List.of() : user.getNominees().stream().map(NomineeResponse::fromEntity).toList();
    }

    @CacheEvict(value = "userNominees", key = "#userId")
    @Transactional
    public Map<String, Object> addUserNominee(String userId, NewNominee request) {
        if (userId == null || userId.isBlank() || request == null
                || request.name() == null || request.name().isBlank()
                || request.relation() == null || request.relation().isBlank()
                || request.aadhaarNo() == null || request.aadhaarNo().isBlank()
                || request.phone() == null || request.phone().isBlank()) {
            return general.response("error", "Invalid nominee details", null);
        }
        User user = userRepository.findById(userId).orElse(null);
        if (user == null) {
            return general.response("error", "User not found", null);
        }
        Nominee nominee = new Nominee();
        nominee.setUser(user);
        nominee.setName(request.name().trim());
        nominee.setRelation(request.relation().trim());
        nominee.setAadharNo(request.aadhaarNo().trim());
        nominee.setMobileNo(request.phone().trim());
        user.getNominees().add(nominee);
        userRepository.save(user);
        return general.response("success", "Nominee added successfully", NomineeResponse.fromEntity(nominee));
    }

    @CacheEvict(value = "userNominees", key = "#userId")
    @Transactional
    public Map<String, Object> updateUserNominee(String userId, String nomineeId, NewNominee request) {
        if (userId == null || userId.isBlank() || nomineeId == null || nomineeId.isBlank()
                || request == null || request.name() == null || request.name().isBlank()
                || request.relation() == null || request.relation().isBlank()
                || request.aadhaarNo() == null || !request.aadhaarNo().matches("^\\d{12}$")
                || request.phone() == null || !request.phone().matches("^\\d{10}$")) {
            return general.response("error", "Invalid nominee details", null);
        }

        Nominee nominee = nomineeRepository.findById(nomineeId)
                .filter(existing -> existing.getUser().getId().equals(userId))
                .orElse(null);
        if (nominee == null) {
            return general.response("error", "Nominee not found for this user", null);
        }

        nominee.setName(request.name().trim());
        nominee.setRelation(request.relation().trim());
        nominee.setAadharNo(request.aadhaarNo().trim());
        nominee.setMobileNo(request.phone().trim());
        nomineeRepository.save(nominee);
        return general.response("success", "Nominee updated successfully", NomineeResponse.fromEntity(nominee));
    }

    @CacheEvict(value = "userNominees", key = "#userId")
    @Transactional
    public Map<String, Object> deleteUserNominee(String userId, String nomineeId) {
        if (userId == null || userId.isBlank() || nomineeId == null || nomineeId.isBlank()) {
            return general.response("error", "Invalid nominee request", null);
        }

        Nominee nominee = nomineeRepository.findById(nomineeId)
                .filter(existing -> existing.getUser().getId().equals(userId))
                .orElse(null);
        if (nominee == null) {
            return general.response("error", "Nominee not found for this user", null);
        }
        if (userSchemeRepository.existsByNomineeNomineeId(nomineeId)) {
            return general.response("error", "This nominee is linked to an investment and cannot be deleted", null);
        }

        User user = nominee.getUser();
        user.getNominees().remove(nominee);
        userRepository.save(user);
        return general.response("success", "Nominee deleted successfully", null);
    }

    @CacheEvict(value = "userPortfolio", key = "#userSchemeId")
    @Transactional
    public Map<String, Object> updateUserSchemeLedger(String userSchemeId, UserSchemeLedgerUpdateRequest request) {
        if (userSchemeId == null || userSchemeId.isBlank() || request == null
                || (request.profitLedger() == null) != (request.reedemLedger() == null)
                || (request.profitLedger() == null && request.sipLedger() == null
                        && request.dailyDepositLedger() == null)) {
            return general.response("error", "Invalid ledger details", null);
        }
        UserScheme userScheme = userSchemeRepository.findById(userSchemeId).orElse(null);
        if (userScheme == null) {
            return general.response("error", "User scheme not found", null);
        }
        try {
            if (request.profitLedger() != null) {
                if ("PENSION".equalsIgnoreCase(userScheme.getScheme().getPlanType())
                        && !isPensionPayoutLedgerWithinContract(
                                userScheme.getPaidAmount(),
                                userScheme.getContractTotalInterestPercentage() == null
                                        ? userScheme.getScheme().getProfitPercentage()
                                        : userScheme.getContractTotalInterestPercentage(),
                                request.profitLedger(),
                                userScheme.getContractTenureDays() == null
                                        ? userScheme.getScheme().getTenureMonths()
                                        : userScheme.getContractTenureDays())) {
                    return general.response("error",
                            "Interest payouts cannot exceed the scheduled contract interest", null);
                }
                replaceLedgers(userScheme, request.profitLedger(), request.reedemLedger());
                userScheme = general.settingNextPayoutDate(userScheme);
            }
            if (request.sipLedger() != null) {
                boolean isSip = "SIP".equalsIgnoreCase(userScheme.getScheme().getPlanType());
                if ((isSip && !isValidSipLedger(request.sipLedger(), userScheme.getScheme()))
                        || (!request.sipLedger().isEmpty()
                                && !isValidSipLedger(request.sipLedger(), userScheme.getScheme()))) {
                    return general.response("error", "Invalid SIP installment schedule", null);
                }
                if ("DAILY".equalsIgnoreCase(userScheme.getScheme().getSipFrequency())
                        && !areDailyPaymentsWithinTerm(
                                request.sipLedger(), userScheme.getPaidDate(), userScheme.getMaturityDate())) {
                    return general.response("error", "Daily payment dates must fall within the bond term", null);
                }
                replaceSipLedger(userScheme, request.sipLedger());
                if (isSip) {
                    userScheme.setPaidAmount(totalSipPaid(request.sipLedger()));
                }
            }
            if (request.dailyDepositLedger() != null) {
                if (!"DAILY_DEPOSIT".equalsIgnoreCase(userScheme.getScheme().getPlanType())
                        || !isValidDailyDepositLedger(
                                request.dailyDepositLedger(),
                                userScheme.getScheme(),
                                userScheme.getPaidDate(),
                                userScheme.getMaturityDate())) {
                    return general.response("error", "Invalid daily deposit ledger", null);
                }
                replaceDailyDepositLedger(userScheme, request.dailyDepositLedger());
                userScheme.setPaidAmount(totalAcceptedDailyDeposit(userScheme.getDailyDepositLedger()));
            }
            userSchemeRepository.saveAndFlush(userScheme);
            return general.response("success", "Profit and redemption ledger updated", null);
        } catch (IllegalArgumentException e) {
            return general.response("error", e.getMessage(), null);
        }
    }

    @CacheEvict(value = "userPortfolio", key = "#userSchemeId")
    @Transactional
    public Map<String, Object> updateUserSchemeDetails(
            String userSchemeId,
            UserSchemeDetailsUpdateRequest request) {

        if (userSchemeId == null || userSchemeId.isBlank() || request == null
                || request.paidAmount() == null || request.paidAmount().signum() < 0
                || request.paidDate() == null || request.maturityDate() == null
                || request.maturityDate().isBefore(request.paidDate())
                || request.nomineeId() == null || request.nomineeId().isBlank() || request.schemeId() == null
                || request.schemeId().isBlank() || !general.isValidSchemeId(request.schemeId())) {
            return general.response("error", "Invalid scheme details", null);
        }

        UserScheme userScheme = userSchemeRepository.findByUserSchemeId(userSchemeId).orElse(null);
        if (userScheme == null) {
            return general.response("error", "User scheme not found", null);
        }

        var nominee = userScheme.getUser().getNominees().stream()
                .filter(item -> request.nomineeId().equals(item.getNomineeId()))
                .findFirst().orElse(null);
        if (nominee == null) {
            return general.response("error", "Nominee does not belong to this user", null);
        }

        Scheme targetScheme = userScheme.getScheme();
        if (!targetScheme.getSchemeId().equals(request.schemeId())) {
            targetScheme = schemeRepository.findById(request.schemeId()).orElse(null);
            if (targetScheme == null) {
                return general.response("error", "New scheme not found", null);
            }
        }
        if (!"SIP".equalsIgnoreCase(targetScheme.getPlanType()) && request.paidAmount().signum() <= 0) {
            return general.response("error", "Paid amount must be greater than zero", null);
        }
        boolean isPension = "PENSION".equalsIgnoreCase(targetScheme.getPlanType());
        boolean isMonthlyFd = isMonthlyFd(targetScheme);
        boolean isDailyDeposit = "DAILY_DEPOSIT".equalsIgnoreCase(targetScheme.getPlanType());
        if (isPension && !isValidPensionTerms(request.profitPercentage(), request.tenureMonths())) {
            return general.response("error", "Pension bonds require a valid monthly interest rate and term", null);
        }
        if (isMonthlyFd && !isValidPensionTerms(request.profitPercentage(), request.tenureMonths())) {
            return general.response("error", "Monthly FD requires a valid monthly profit rate and term", null);
        }
        if (isPension && !request.paidDate().plusMonths(request.tenureMonths()).equals(request.maturityDate())) {
            return general.response("error", "Pension maturity date must match the contracted term", null);
        }
        if (isMonthlyFd
                && !request.paidDate().plusMonths(request.tenureMonths()).equals(request.maturityDate())) {
            return general.response("error", "Monthly FD maturity date must match the contracted term", null);
        }
        if (isDailyDeposit
                && !request.paidDate().plusMonths(targetScheme.getTenureMonths()).equals(request.maturityDate())) {
            return general.response("error", "Daily Deposit maturity date must match the scheme term", null);
        }
        Scheme currentScheme = userScheme.getScheme();
        Double currentProfitPercentage = userScheme.getContractTotalInterestPercentage() != null
                ? userScheme.getContractTotalInterestPercentage()
                : currentScheme.getProfitPercentage();
        Integer currentTenureMonths = userScheme.getContractTenureDays() != null
                ? userScheme.getContractTenureDays()
                : getSchemeTenureMonths(currentScheme);
        boolean contractTermsChanged = (isPension || isMonthlyFd) && (userScheme.getPaidAmount() == null
                || userScheme.getPaidAmount().compareTo(request.paidAmount()) != 0
                || !java.util.Objects.equals(currentProfitPercentage, request.profitPercentage())
                || !java.util.Objects.equals(currentTenureMonths, request.tenureMonths())
                || !java.util.Objects.equals(userScheme.getPaidDate(), request.paidDate())
                || !java.util.Objects.equals(currentScheme.getSchemeId(), targetScheme.getSchemeId()));
        if (contractTermsChanged && userScheme.getProfitLedger().stream().anyMatch(UserSchemeProfitLedger::isPaid)) {
            return general.response(
                    "error",
                    isPension
                            ? "Pension terms cannot be changed after an interest installment is marked paid"
                            : "Monthly FD terms cannot be changed after a payout is marked paid",
                    null);
        }

        LocalDateTime enrollmentDate = LocalDateTime.of(
                request.paidDate(),
                userScheme.getEnrollmentDate() == null
                        ? LocalTime.now(IST)
                        : userScheme.getEnrollmentDate().toLocalTime());

        LocalDate maturityDate = request.maturityDate();
        LocalDate today = general.getCurrentDate();
        userScheme.setScheme(targetScheme);

        userScheme.setPaidAmount(request.paidAmount());
        userScheme.setContractTotalInterestPercentage(
                isPension || isMonthlyFd ? request.profitPercentage() : null);
        userScheme.setContractTenureDays(isPension || isMonthlyFd ? request.tenureMonths() : null);
        userScheme.setPaidDate(request.paidDate());
        userScheme.setEnrollmentDate(enrollmentDate);
        userScheme.setNominee(nominee);
        userScheme.setMaturityDate(maturityDate);
        // Option 2: Using negated OR
        if (!(isPension || isDailyDeposit))
            userScheme.setNextPayoutDate(
                    general.calculateNextPayoutDate(
                            enrollmentDate,
                            userScheme.getScheme().getPayoutFrequency(),
                            userScheme.getScheme().getTenure()));

        if (isPension && (contractTermsChanged || userScheme.getProfitLedger().isEmpty())) {
            replacePensionInterestSchedule(userScheme, request.paidDate());
        }
        if (isMonthlyFd && (contractTermsChanged || userScheme.getProfitLedger().isEmpty())) {
            replaceMonthlyFdInterestSchedule(userScheme, request.paidDate());
        }

        if (maturityDate.isEqual(today)) {
            userScheme.setStatus(UserSchemeStatus.MATURED);
        } else if (maturityDate.isBefore(today)) {
            userScheme.setStatus(UserSchemeStatus.WITHDRAWN);
        } else {
            userScheme.setStatus(UserSchemeStatus.ACTIVE);
        }

        userSchemeRepository.save(userScheme);
        return general.response("success", "Scheme details updated", null);
    }

    private boolean isValidPensionTerms(Double profitPercentage, Integer tenureMonths) {
        return profitPercentage != null && Double.isFinite(profitPercentage) && profitPercentage >= 0
                && tenureMonths != null && tenureMonths > 0;
    }

    private boolean isMonthlyFd(Scheme scheme) {
        return "FD".equalsIgnoreCase(scheme.getPlanType())
                && "monthly".equalsIgnoreCase(scheme.getPayoutFrequency());
    }

    private Integer getSchemeTenureMonths(Scheme scheme) {
        if (scheme.getTenureMonths() != null) {
            return scheme.getTenureMonths();
        }
        return scheme.getTenure() == null
                ? null
                : Math.max(1, (int) Math.round(scheme.getTenure() / 30.0));
    }

    private boolean isPensionPayoutLedgerWithinContract(
            BigDecimal principal,
            Double monthlyInterestPercentage,
            List<UserSchemeProfitLedgerRequest> payouts, int months) {
        if (payouts == null || payouts.stream().anyMatch(
                payout -> payout == null || payout.profitAmount() == null
                        || payout.profitAmount().signum() < 0 || payout.profitDate() == null)) {
            return false;
        }
        BigDecimal totalPayouts = payouts.stream()
                .map(UserSchemeProfitLedgerRequest::profitAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return totalPayouts.compareTo(
                general.calculatePensionInterestAmount(principal, monthlyInterestPercentage, months)) <= 0;
    }

    private void replacePensionInterestSchedule(UserScheme userScheme, LocalDate enrollmentDate) {
        userScheme.getProfitLedger().clear();
        BigDecimal monthlyInterest = general.calculatePensionMonthlyInterestAmount(
                userScheme.getPaidAmount(),
                userScheme.getContractTotalInterestPercentage());
        for (int month = 1; month <= userScheme.getContractTenureDays(); month++) {
            UserSchemeProfitLedger payout = new UserSchemeProfitLedger();
            payout.setUserScheme(userScheme);
            payout.setProfitAmount(monthlyInterest);
            payout.setProfitDate(enrollmentDate.plusMonths(month));
            payout.setPaid(false);
            userScheme.getProfitLedger().add(payout);
        }
    }

    private void replaceMonthlyFdInterestSchedule(UserScheme userScheme, LocalDate enrollmentDate) {
        userScheme.getProfitLedger().clear();
        BigDecimal monthlyProfit = general.calculatePensionMonthlyInterestAmount(
                userScheme.getPaidAmount(),
                userScheme.getContractTotalInterestPercentage());
        for (int month = 1; month <= userScheme.getContractTenureDays(); month++) {
            UserSchemeProfitLedger payout = new UserSchemeProfitLedger();
            payout.setUserScheme(userScheme);
            payout.setProfitAmount(monthlyProfit);
            payout.setProfitDate(enrollmentDate.plusMonths(month));
            payout.setPaid(false);
            userScheme.getProfitLedger().add(payout);
        }
    }

    private void replaceLedgers(UserScheme userScheme,
            List<UserSchemeProfitLedgerRequest> profits,
            List<UserSchemeReedemLedgerRequest> redeems) {
        Map<Long, UserSchemeProfitLedger> existingProfits = userScheme.getProfitLedger().stream()
                .filter(entry -> entry.getId() != null)
                .collect(Collectors.toMap(UserSchemeProfitLedger::getId, Function.identity()));
        Set<Long> retainedProfitIds = new HashSet<>();
        List<UserSchemeProfitLedger> newProfits = new ArrayList<>();
        for (UserSchemeProfitLedgerRequest request : profits) {
            if (request == null || request.profitAmount() == null || request.profitAmount().signum() < 0
                    || request.profitDate() == null) {
                throw new IllegalArgumentException("Profit amounts cannot be negative");
            }
            UserSchemeProfitLedger entry;
            if (request.id() != null) {
                entry = existingProfits.get(request.id());
                if (entry == null || !retainedProfitIds.add(request.id())) {
                    throw new IllegalArgumentException("Invalid or duplicate profit ledger entry");
                }
            } else {
                entry = new UserSchemeProfitLedger();
                entry.setUserScheme(userScheme);
                entry.setPaid(request.paid() != null
                        ? request.paid()
                        : !"PENSION".equalsIgnoreCase(userScheme.getScheme().getPlanType()));
                newProfits.add(entry);
            }
            entry.setProfitAmount(request.profitAmount());
            entry.setProfitDate(request.profitDate());
            if (request.paid() != null) {
                entry.setPaid(request.paid());
            }
        }
        userScheme.getProfitLedger().removeIf(
                entry -> entry.getId() != null && !retainedProfitIds.contains(entry.getId()));
        userScheme.getProfitLedger().addAll(newProfits);
        boolean isPension = "PENSION".equalsIgnoreCase(userScheme.getScheme().getPlanType());
        Map<Long, UserSchemeReedemLedger> existingRedemptions = userScheme.getReedemLedger().stream()
                .filter(entry -> entry.getId() != null)
                .collect(Collectors.toMap(UserSchemeReedemLedger::getId, Function.identity()));
        Set<Long> retainedRedemptionIds = new HashSet<>();
        List<UserSchemeReedemLedger> newRedemptions = new ArrayList<>();
        for (UserSchemeReedemLedgerRequest request : redeems) {
            if (request == null || request.redeemAmount() == null || request.redeemAmount().signum() < 0) {
                throw new IllegalArgumentException("Redeem amounts cannot be negative");
            }
            UserSchemeReedemLedger entry;
            if (request.id() != null) {
                entry = existingRedemptions.get(request.id());
                if (entry == null || !retainedRedemptionIds.add(request.id())) {
                    throw new IllegalArgumentException("Invalid or duplicate redemption ledger entry");
                }
            } else {
                entry = new UserSchemeReedemLedger();
                entry.setUserScheme(userScheme);
                if (isPension) {
                    entry.setStatus(ReedeemStatus.COMPLETED);
                    entry.setRedeemType(RedeemType.INTEREST_REDEEM);
                }
                newRedemptions.add(entry);
            }
            entry.setRedeemAmount(request.redeemAmount());
            entry.setRedeemDate(request.redeemDate());
        }
        userScheme.getReedemLedger().removeIf(entry -> entry.getId() == null
                || (!retainedRedemptionIds.contains(entry.getId())
                        && !(isPension && general.isPensionPrincipalRedemptionType(entry.getRedeemType()))));
        userScheme.getReedemLedger().addAll(newRedemptions);
    }

    private boolean isValidSipLedger(List<SipInstallmentRequest> installments, Scheme scheme) {
        final String schemeId = scheme.getSchemeId();

        if (installments == null || installments.isEmpty()) {
            log.warn("SIP ledger rejected [scheme={}]: ledger is null or empty", schemeId);
            return false;
        }

        final boolean daily = "DAILY".equalsIgnoreCase(scheme.getSipFrequency());
        log.debug("Validating SIP ledger [scheme={}, frequency={}, rows={}]",
                schemeId, scheme.getSipFrequency(), installments.size());

        Map<LocalDate, BigDecimal> depositsByDate = new HashMap<>();

        for (int i = 0; i < installments.size(); i++) {
            final int rowNo = i + 1;
            final SipInstallmentRequest row = installments.get(i);

            if (row == null) {
                log.warn("SIP ledger rejected [scheme={}, row={}]: row is null", schemeId, rowNo);
                return false;
            }
            // if (row.installmentDate() == null) {
            // log.warn("SIP ledger rejected [scheme={}, row={}]: installmentDate is
            // missing, row={}",
            // schemeId, rowNo, row);
            // return false;
            // }
            if (row.dueAmount() == null) {
                log.warn("SIP ledger rejected [scheme={}, row={}]: dueAmount is missing, row={}",
                        schemeId, rowNo, row);
                return false;
            }

            final BigDecimal paidAmount = row.paidAmount() == null ? BigDecimal.ZERO : row.paidAmount();

            if (paidAmount.signum() < 0) {
                log.warn("SIP ledger rejected [scheme={}, row={}]: paidAmount {} is negative, row={}",
                        schemeId, rowNo, paidAmount, row);
                return false;
            }

            if (daily) {
                if (row.dueAmount().signum() < 0) {
                    log.warn("SIP ledger rejected [scheme={}, row={}]: dueAmount {} is negative, row={}",
                            schemeId, rowNo, row.dueAmount(), row);
                    return false;
                }
                if (paidAmount.compareTo(MAX_DAILY_SIP_DEPOSIT) > 0) {
                    log.warn(
                            "SIP ledger rejected [scheme={}, row={}]: paidAmount {} is above the daily maximum {}, row={}",
                            schemeId, rowNo, paidAmount, MAX_DAILY_SIP_DEPOSIT, row);
                    return false;
                }
                if (paidAmount.signum() > 0) {
                    if (row.paidDate() == null) {
                        log.warn("SIP ledger rejected [scheme={}, row={}]: paidAmount {} has no paidDate, row={}",
                                schemeId, rowNo, paidAmount, row);
                        return false;
                    }
                    final BigDecimal dayTotal = depositsByDate.merge(row.paidDate(), paidAmount, BigDecimal::add);
                    if (dayTotal.compareTo(MAX_DAILY_SIP_DEPOSIT) > 0) {
                        log.warn(
                                "SIP ledger rejected [scheme={}, row={}]: deposits on {} total {}, above the daily maximum {}",
                                schemeId, rowNo, row.paidDate(), dayTotal, MAX_DAILY_SIP_DEPOSIT);
                        return false;
                    }
                }
            } else {
                if (row.dueAmount().compareTo(scheme.getMinimumAmount()) < 0) {
                    log.warn(
                            "SIP ledger rejected [scheme={}, row={}]: dueAmount {} is below the scheme minimum {}, row={}",
                            schemeId, rowNo, row.dueAmount(), scheme.getMinimumAmount(), row);
                    return false;
                }
                if (row.dueAmount().compareTo(scheme.getMaximumAmount()) > 0) {
                    log.warn(
                            "SIP ledger rejected [scheme={}, row={}]: dueAmount {} is above the scheme maximum {}, row={}",
                            schemeId, rowNo, row.dueAmount(), scheme.getMaximumAmount(), row);
                    return false;
                }
            }
        }

        log.debug("SIP ledger accepted [scheme={}, rows={}]", schemeId, installments.size());
        return true;
    }

    private boolean isValidDailyDepositLedger(
            List<DailyDepositRequest> deposits,
            Scheme scheme,
            LocalDate startDate,
            LocalDate maturityDate) {
        if (deposits == null || deposits.isEmpty() || scheme.getMinimumAmount() == null) {
            return false;
        }

        Map<LocalDate, BigDecimal> depositsByDate = new HashMap<>();
        for (DailyDepositRequest deposit : deposits) {
            if (deposit == null || deposit.depositDate() == null || deposit.depositAmount() == null
                    || deposit.depositAmount().compareTo(scheme.getMinimumAmount()) < 0
                    || deposit.depositAmount().compareTo(DailyDeposit.MAX_PER_DAY) > 0
                    || (deposit.paymentMode() != null && deposit.paymentMode().length() > 30)
                    || (deposit.transactionReference() != null && deposit.transactionReference().length() > 100)
                    || (deposit.proofUrl() != null && deposit.proofUrl().length() > 500)
                    || (startDate != null && deposit.depositDate().isBefore(startDate))
                    || (maturityDate != null && !deposit.depositDate().isBefore(maturityDate))) {
                return false;
            }

            BigDecimal dailyTotal = depositsByDate.merge(
                    deposit.depositDate(), deposit.depositAmount(), BigDecimal::add);
            if (dailyTotal.compareTo(DailyDeposit.MAX_PER_DAY) > 0) {
                return false;
            }
        }
        return true;
    }

    private BigDecimal totalDailyDeposit(List<DailyDepositRequest> deposits) {
        return deposits.stream()
                .map(DailyDepositRequest::depositAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private void replaceDailyDepositLedger(UserScheme userScheme, List<DailyDepositRequest> deposits) {
        Map<String, DailyDeposit> existingDeposits = userScheme.getDailyDepositLedger().stream()
                .collect(Collectors.toMap(DailyDeposit::getDepositId, deposit -> deposit));
        Set<String> rejectedDepositIds = existingDeposits.values().stream()
                .filter(deposit -> !deposit.isAccepted())
                .map(DailyDeposit::getDepositId)
                .collect(Collectors.toSet());
        Set<String> requestedDepositIds = deposits.stream()
                .map(DailyDepositRequest::depositId)
                .filter(id -> id != null && !id.isBlank())
                .collect(Collectors.toSet());
        if (!requestedDepositIds.containsAll(rejectedDepositIds)) {
            throw new IllegalArgumentException("Rejected deposit entries cannot be removed from the ledger.");
        }
        userScheme.getDailyDepositLedger().clear();
        for (DailyDepositRequest request : deposits) {
            DailyDeposit existing = request.depositId() == null ? null : existingDeposits.get(request.depositId());
            String depositId = existing == null ? null : existing.getDepositId();
            String paymentMode = request.paymentMode() == null && existing != null
                    ? existing.getPaymentMode()
                    : request.paymentMode();
            String transactionReference = request.transactionReference() == null && existing != null
                    ? existing.getTransactionReference()
                    : request.transactionReference();
            String proofUrl = request.proofUrl() == null && existing != null
                    ? existing.getProofUrl()
                    : request.proofUrl();
            boolean accepted = existing == null || existing.isAccepted();
            userScheme.getDailyDepositLedger().add(
                    new DailyDeposit(depositId, request.depositDate(), request.depositAmount(),
                            paymentMode, transactionReference, proofUrl, accepted));
        }
    }

    private BigDecimal totalAcceptedDailyDeposit(List<DailyDeposit> deposits) {
        return deposits.stream()
                .filter(DailyDeposit::isAccepted)
                .map(DailyDeposit::getDepositAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private boolean areDailyPaymentsWithinTerm(
            List<SipInstallmentRequest> installments,
            LocalDate startDate,
            LocalDate maturityDate) {
        return installments != null && startDate != null && maturityDate != null
                && installments.stream()
                        .filter(installment -> installment != null
                                && installment.paidAmount() != null
                                && installment.paidAmount().signum() > 0)
                        .allMatch(installment -> installment.paidDate() != null
                                && !installment.paidDate().isBefore(startDate)
                                && installment.paidDate().isBefore(maturityDate));
    }

    private BigDecimal totalSipPaid(List<SipInstallmentRequest> installments) {
        return installments.stream()
                .map(installment -> installment.paidAmount() == null ? BigDecimal.ZERO : installment.paidAmount())
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private void replaceSipLedger(UserScheme userScheme, List<SipInstallmentRequest> installments) {
        userScheme.getSipLedger().clear();
        for (SipInstallmentRequest request : installments) {
            SipInstallment installment = new SipInstallment();
            installment.setInstallmentDate(request.installmentDate());
            installment.setDueDate(request.dueDate() == null ? request.installmentDate() : request.dueDate());
            installment.setPaidDate(request.paidDate());
            installment.setDueAmount(request.dueAmount());
            installment.setPaidAmount(request.paidAmount() == null ? BigDecimal.ZERO : request.paidAmount());
            userScheme.getSipLedger().add(installment);
        }
    }

    @Caching(evict = {
            @CacheEvict(value = "overviewStats", key = "'adminOverview'"),
            @CacheEvict(value = "userPortfolio", key = "#p0")
    })
    @Transactional
    public Map<String, Object> activateUsersScheme(String userId, String userSchemeId, BigDecimal paidAmount,
            LocalDate paidDate, String amountFrom, String submitTo, Double totalInterestPercentage,
            Integer tenureMonths) {
        if (userSchemeId == null || userSchemeId.isBlank() || paidAmount == null
                || paidAmount.compareTo(BigDecimal.ZERO) <= 0 || paidDate == null || amountFrom == null
                || submitTo == null || amountFrom.isBlank() || submitTo.isBlank()) {
            return general.response("error", "Please fill all feilds....", null);
        }

        UserScheme userScheme = null;
        User user = null;
        Scheme scheme = null;

        try {
            Map<String, Object> isUserSchemeValid = isUserSchemeValid(userSchemeId);
            if (isUserSchemeValid.isEmpty()) {
                log.error("error while getting user scheme for id {}", userSchemeId);
                return general.response("error", "Invaild request...", null);
            }
            userScheme = (UserScheme) isUserSchemeValid.get("userScheme");
            user = (User) isUserSchemeValid.get("user");
            scheme = (Scheme) isUserSchemeValid.get("scheme");
            boolean isPension = "PENSION".equalsIgnoreCase(scheme.getPlanType());
            boolean isDailyDeposit = "DAILY_DEPOSIT".equalsIgnoreCase(scheme.getPlanType());
            if (isPension && (!isValidPensionTerms(totalInterestPercentage, tenureMonths)
                    || paidDate.isAfter(general.getCurrentDate()))) {
                return general.response("error",
                        "Pension approval requires a valid monthly rate, term, and payment date",
                        null);
            }
            if (isDailyDeposit
                    && (paidAmount.compareTo(scheme.getMinimumAmount()) < 0
                            || paidAmount.compareTo(DailyDeposit.MAX_PER_DAY) > 0)) {
                return general.response("error",
                        "Daily deposits must meet the scheme minimum and stay within the ₹2,000 daily limit",
                        null);
            }

            LocalDateTime enrollmentDate = LocalDateTime.of(
                    paidDate,
                    LocalDateTime.now(ZoneId.of("Asia/Kolkata")).toLocalTime());
            LocalDate maturityDate = isPension
                    ? paidDate.plusMonths(tenureMonths)
                    : isDailyDeposit
                            ? paidDate.plusMonths(scheme.getTenureMonths())
                            : general.calculateMaturityDate(enrollmentDate, scheme.getTenure());

            // approved user
            userScheme.setIsApproved(true);

            // set paid amount and date
            userScheme.setPaidAmount(paidAmount);
            userScheme.setPaidDate(paidDate);
            userScheme.setEnrollmentDate(enrollmentDate);
            userScheme.setMaturityDate(maturityDate);
            if (isDailyDeposit) {
                userScheme.getDailyDepositLedger().clear();
                userScheme.getDailyDepositLedger().add(new DailyDeposit(paidDate, paidAmount));
            }
            userScheme.setContractTotalInterestPercentage(isPension ? totalInterestPercentage : null);
            userScheme.setContractTenureDays(isPension ? tenureMonths : null);
            if (isPension) {
                replacePensionInterestSchedule(userScheme, paidDate);
            }
            userScheme.setNextPayoutDate(isPension ? null
                    : general.calculateNextPayoutDate(
                            enrollmentDate, scheme.getPayoutFrequency(), scheme.getTenure()));
            LocalDate today = general.getCurrentDate();
            if (isPension && !maturityDate.isAfter(today)) {
                userScheme.setStatus(UserSchemeStatus.MATURED);
            } else if (maturityDate.isBefore(today.minusDays(15))) {
                userScheme.setStatus(UserSchemeStatus.WITHDRAWN);
            } else if (!maturityDate.isAfter(today)) {
                userScheme.setStatus(UserSchemeStatus.MATURED);
            } else {
                userScheme.setStatus(UserSchemeStatus.ACTIVE);
            }
            userScheme.setAmountFrom(amountFrom);
            userScheme.setSubmitTo(submitTo);
            userSchemeRepository.save(userScheme);
            // convert localdate to localdatetime paidDate=dateTime
            LocalDateTime settlementDate = LocalDateTime.of(paidDate,
                    LocalDateTime.now(ZoneId.of("Asia/Kolkata")).toLocalTime());

            transactionService.createDepositTransaction(userScheme, user, paidAmount, settlementDate,
                    TransactionType.DEPOSIT,
                    "Initial Deposit");
            return general.response("success",
                    user.getName() + " is approved for " + scheme.getSchemeName() + " successfully..",
                    UserSchemeResponse.toUserSchemeResponse(userScheme));

        } catch (Exception e) {
            log.error("Error activating user scheme {}", userSchemeId, e);
            return general.response("error", "Error in approving user scheme", null);
        } finally {
            if (userScheme != null && scheme != null && user != null) {
                activityLogService.log("AdminId", "Admin Name", "Admin",
                        ActivityType.SCHEME_ENROLLED,
                        user.getName() + " has approved for " + scheme.getSchemeName(), "user",
                        user.getId(), null);
            }
        }
    }

    // helper function
    private Map<String, Object> isUserSchemeValid(String id) {
        UserScheme userScheme = apiService.getUserSchemeById(id);
        if (userScheme == null)
            return Map.of();

        User user = userScheme.getUser();
        if (user == null)
            return Map.of();

        Scheme scheme = userScheme.getScheme();
        if (scheme == null)
            return Map.of();

        return Map.of("userScheme", userScheme, "user", user, "scheme", scheme);
    }

    public Map<String, Object> rejectUserScheme(String userSchemeId) {
        if (userSchemeId == null || userSchemeId.isBlank()) {
            return general.response("error", "User scheme id is required", null);
        }
        UserScheme userScheme = null;
        User user = null;
        Scheme scheme = null;

        try {
            Map<String, Object> schemeContext = isUserSchemeValid(userSchemeId);
            if (schemeContext.isEmpty()) {
                return general.response("error", "User scheme not found", null);
            }

            userScheme = (UserScheme) schemeContext.get("userScheme");
            user = (User) schemeContext.get("user");
            scheme = (Scheme) schemeContext.get("scheme");

            userSchemeRepository.deleteById(userSchemeId);
            activityLogService.log(
                    "adminId",
                    "adminName",
                    "Admin",
                    ActivityType.SCHEME_REJECTED,
                    "User: " + user.getName() + " is rejected for " + scheme.getSchemeName(),
                    "user",
                    userScheme.getUser().getId(),
                    null);

            return general.response("success", "Enrollment rejected successfully", null);
        } catch (Exception e) {
            log.error("Error rejecting user scheme {}", userSchemeId, e);
            return general.response("error", "Error in rejecting user scheme", null);
        }
    }
    // Assumes localFileStorageService has: String store(MultipartFile, String
    // folder),
    // String storeBytes(byte[], String ext, String folder), and void delete(String
    // url).
    // If delete(...) doesn't exist yet, add it (best-effort removal of a stored
    // file).

    private static final float MAX_PREVIEW_UPSCALE = 3.0f; // avoid blowing up tiny pages

    @CacheEvict(value = "userPortfolio", key = "#p0")
    public Map<String, Object> addBondDetails(String userId, String userSchemeId, String bondNumber,
            MultipartFile images,
            boolean isUpdate) {
        String newPdfUrl = null;
        String newImageUrl = null;
        boolean saved = false;

        try {
            // 1. Heavy work first (no DB connection held)
            boolean hasFile = images != null && !images.isEmpty();

            if (hasFile) {
                String folder = "bonds/" + userSchemeId;
                if ("application/pdf".equalsIgnoreCase(images.getContentType())) {
                    byte[] preview = renderPdfFirstPage(images); // validates size + renders
                    newImageUrl = localFileStorageService.storeBytes(preview, ".webp", folder);
                    newPdfUrl = localFileStorageService.store(images, folder);
                } else {
                    newImageUrl = localFileStorageService.store(images, folder);
                }
            }

            // 2. Short DB work
            UserScheme userScheme = userSchemeRepository.findByUserSchemeId(userSchemeId).orElse(null);
            if (userScheme == null) {
                return general.response("error", "User scheme not found", null);
            }

            if (bondNumber != null && !bondNumber.isBlank()) {
                userScheme.setBondNumber(bondNumber.trim());
            }

            String oldImageUrl = userScheme.getBondImageURL();
            String oldPdfUrl = userScheme.getBondPdfURL();

            if (hasFile) {
                userScheme.setBondImageURL(newImageUrl);
                userScheme.setBondPdfURL(newPdfUrl); // becomes null on plain image upload
            }

            Scheme s = userScheme.getScheme();
            LocalDateTime todayDateTime = general.getCurrentDateTime();

            if (userScheme.getEnrollmentDate() == null) {
                userScheme.setEnrollmentDate(todayDateTime);
                userScheme.setStatus(UserSchemeStatus.ACTIVE);
                userScheme.setNextPayoutDate(
                        general.calculateNextPayoutDate(todayDateTime, s.getPayoutFrequency(), s.getTenure()));
                userScheme.setMaturityDate(general.calculateMaturityDate(todayDateTime, s.getTenure()));
            }
            userSchemeRepository.save(userScheme);
            saved = true;

            // 3. DB save succeeded: remove the replaced files (best effort)
            if (hasFile) {
                deleteQuietly(oldImageUrl);
                deleteQuietly(oldPdfUrl);
            }

            return general.response("success", "Bond details added successfully...", Map.of(
                    "userSchemeId", userScheme.getUserSchemeId(),
                    "bondNumber", userScheme.getBondNumber() != null ? userScheme.getBondNumber() : "",
                    "bondImageURL", userScheme.getBondImageURL() != null ? userScheme.getBondImageURL() : "",
                    "bondPdfUrl", userScheme.getBondPdfURL() != null ? userScheme.getBondPdfURL() : ""));
        } catch (IllegalArgumentException | IllegalStateException e) {
            log.warn("Bond upload rejected for userSchemeId={}: {}", userSchemeId, e.getMessage());
            return general.response("error", e.getMessage(), null);
        } catch (Exception e) {
            log.error("Error in adding bond details for userSchemeId={}, bondNumber={}", userSchemeId, bondNumber, e);
            return general.response("error", "Error in adding bond details", Map.of(
                    "error", e.getMessage() != null ? e.getMessage() : "Unknown error"));
        } finally {
            // Anything we stored but never committed to the DB is an orphan: remove it
            if (!saved) {
                deleteQuietly(newImageUrl);
                deleteQuietly(newPdfUrl);
            }
        }
    }

    private void deleteQuietly(String url) {
        if (url == null || url.isBlank()) {
            return;
        }
        try {
            localFileStorageService.delete(url);
        } catch (Exception e) {
            log.warn("Could not delete file {}: {}", url, e.getMessage());
        }
    }

    private byte[] renderPdfFirstPage(MultipartFile pdfFile) throws Exception {
        if (pdfFile.getSize() > MAX_PDF_SIZE_BYTES) {
            throw new IllegalArgumentException("PDF must not exceed 2 MB.");
        }

        if (!pdfRenderPermits.tryAcquire(15, TimeUnit.SECONDS)) {
            throw new IllegalStateException("Server busy hai, thodi der baad try karein");
        }

        try (PDDocument document = Loader.loadPDF(pdfFile.getBytes())) {
            if (document.getNumberOfPages() == 0) {
                throw new IllegalArgumentException("PDF contains no pages");
            }

            PDRectangle box = document.getPage(0).getCropBox(); // the visible page area
            float maxDim = Math.max(box.getWidth(), box.getHeight()); // rotation doesn't change the max side

            // Scale so the longest side is about PDF_PREVIEW_MAX_DIMENSION_PIXELS (up or
            // down)
            float scale = Math.min(MAX_PREVIEW_UPSCALE, PDF_PREVIEW_MAX_DIMENSION_PIXELS / maxDim);

            PDFRenderer renderer = new PDFRenderer(document);
            renderer.setSubsamplingAllowed(true); // much faster for scanned PDFs

            BufferedImage preview = renderer.renderImage(0, scale, ImageType.RGB);
            try {
                return toWebp(preview, WEBP_QUALITY);
            } finally {
                preview.flush();
            }
        } finally {
            pdfRenderPermits.release();
        }
    }

    private byte[] toWebp(BufferedImage image, float quality) throws IOException {
        Iterator<ImageWriter> writers = ImageIO.getImageWritersByFormatName("webp");
        if (!writers.hasNext()) {
            throw new IOException("No WebP ImageWriter found. Please check your dependencies.");
        }

        ImageWriter writer = writers.next();
        try (ByteArrayOutputStream out = new ByteArrayOutputStream();
                ImageOutputStream ios = ImageIO.createImageOutputStream(out)) {

            ImageWriteParam param = writer.getDefaultWriteParam();

            if (param.canWriteCompressed()) {
                param.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
                param.setCompressionType(param.getCompressionTypes()[0]);
                param.setCompressionQuality(quality);
            }

            writer.setOutput(ios);
            writer.write(null, new IIOImage(image, null, null), param);
            ios.flush();
            return out.toByteArray();
        } finally {
            writer.dispose();
        }
    }

    @Cacheable(value = "activityTypes", key = "'all'")
    public List<String> getAllStoredActivityTypes() {
        return activityLogRepository.findDistinctTypes().stream()
                .map(ActivityType::name)
                .toList(); // Immutable list, minimal memory footprint
    }

    @Transactional(readOnly = true)
    public PagedResponse<AdminTransactionResponse> getTransactions(
            String statusFilter, int offset, int limit) {
        int pageNumber = offset / limit; // Spring Data pages are page-index based
        Pageable pageable = PageRequest.of(pageNumber, limit, Sort.by(Sort.Direction.DESC, "createdAt"));
        List<TransactionStatus> rejectedStatuses = List.of(TransactionStatus.FAILED, TransactionStatus.REFUNDED,
                TransactionStatus.REJECTED);
        Transaction.TransactionType depositType = Transaction.TransactionType.DEPOSIT;

        var page = switch (statusFilter) {
            case "pending" -> transactionRepository.findWithdrawalsByStatus(
                    TransactionStatus.PENDING, depositType, pageable);
            case "processed" -> transactionRepository.findWithdrawalsByStatus(
                    TransactionStatus.PROCESSED, depositType, pageable);
            case "approved" -> transactionRepository.findWithdrawalsByStatus(
                    TransactionStatus.SUCCESS, depositType, pageable);
            case "rejected" -> transactionRepository.findWithdrawalsByStatusIn(
                    rejectedStatuses, depositType, pageable);
            default -> transactionRepository.findWithdrawals(depositType, pageable);
        };

        var mapped = page.map(AdminTransactionResponse::fromEntity);
        return PagedResponse.from(mapped, offset, limit);
    }

    @Transactional
    public AdminTransactionResponse approve(String txnId, String remId) {
        Transaction txn = getPendingOrThrow(txnId);
        User user = txn.getUser();
        List<UserSchemeReedemLedger> usrlList = txn.getUserScheme().getReedemLedger();
        UserSchemeReedemLedger requestedRedemption = usrlList == null ? null
                : usrlList.stream()
                        .filter(ledger -> ledger.getStatus() == ReedeemStatus.REQUESTED
                                && ledger.getRedeemAmount() != null
                                && ledger.getRedeemAmount().compareTo(txn.getAmount()) == 0)
                        .max(Comparator.comparing(UserSchemeReedemLedger::getId,
                                Comparator.nullsFirst(Long::compareTo)))
                        .orElse(null);
        if (requestedRedemption != null) {
            requestedRedemption.setStatus(ReedeemStatus.IN_PROGRESS);
            reedemLedgerRepository.save(requestedRedemption);
        } else if (txn.getType() != Transaction.TransactionType.AGGRESSIVE_WITHDRAWAL) {
            log.error("No matching requested redemption ledger found for transaction {}", txnId);
            return null;
        }

        Remitter rr = remitterRepository.findByRemitterId(remId)
                .orElseThrow(() -> new RuntimeException("Remitter not found"));
        List<Transaction> remitterTransactions = rr.getTransactions() != null ? rr.getTransactions()
                : new ArrayList<>();
        remitterTransactions.add(txn);
        rr.setTransactions(remitterTransactions);
        txn.setRemitter(rr);
        txn.setStatus(TransactionStatus.PROCESSED);
        remitterRepository.save(rr);
        Transaction saved = transactionRepository.save(txn);

        try {
            crucialNotificationService.notifyAllForEssentialAction(
                    EssentialActionType.WITHDRAWAL_APPROVED,
                    user,
                    List.of(),
                    rr,
                    "/dashboard/transactions",
                    Map.of("amount", txn.getAmount() != null ? txn.getAmount().toString() : "0", "txnId", txn.getId()));
        } catch (Exception e) {
            log.error("Error notifying user for withdrawal approval because: {}", e.getMessage());
        }

        return AdminTransactionResponse.fromEntity(saved);
    }

    @Transactional
    public AdminTransactionResponse reject(String txnId, String reason) {
        Transaction txn = getPendingOrThrow(txnId);
        Transaction saved;
        try {
            UserScheme userScheme = txn.getUserScheme();
            List<UserSchemeReedemLedger> requestedRedemptions = userScheme.getReedemLedger();
            UserSchemeReedemLedger redemption = requestedRedemptions == null ? null
                    : requestedRedemptions.stream()
                            .filter(ledger -> (ledger.getStatus() == ReedeemStatus.REQUESTED
                                    || ledger.getStatus() == ReedeemStatus.IN_PROGRESS)
                                    && ledger.getRedeemAmount() != null
                                    && ledger.getRedeemAmount().compareTo(txn.getAmount()) == 0)
                            .max(Comparator.comparing(UserSchemeReedemLedger::getId,
                                    Comparator.nullsFirst(Long::compareTo)))
                            .orElse(null);
            if (redemption == null && txn.getType() != Transaction.TransactionType.AGGRESSIVE_WITHDRAWAL) {
                log.error("No matching redemption ledger found for rejected transaction {}", txnId);
                return null;
            }
            if (redemption != null) {
                redemption.setStatus(ReedeemStatus.REJECTED);
                reedemLedgerRepository.save(redemption);
            }
            txn.setStatus(TransactionStatus.REJECTED);
            txn.setFailureReason(reason != null ? reason : "Rejected by admin");
            userScheme.setStatus(UserSchemeStatus.MATURED);
            userSchemeRepository.save(userScheme);
            saved = transactionRepository.save(txn);
        } catch (Exception e) {
            log.error("Error in rejecting transaction: {}", e.getMessage());
            return null;
        }
        try {
            crucialNotificationService.notifyUser(
                    EssentialActionType.WITHDRAWAL_REJECTED,
                    txn.getUser(),
                    "/dashboard/transactions",
                    Map.of("amount", txn.getAmount() != null ? txn.getAmount().toString() : "0", "txnId", txn.getId(),
                            "reason", reason != null ? reason : "Rejected by admin"));
        } catch (Exception e) {
            log.error("Error notifying user for withdrawal rejection because: {}", e.getMessage());
        }

        return AdminTransactionResponse.fromEntity(saved);
    }

    private Transaction getPendingOrThrow(String txnId) {
        Optional<Transaction> txn = transactionRepository.findByTxnId(txnId);
        if (txn.isEmpty()) {
            throw new IllegalTransactionStateException(
                    "Transaction " + txnId + " not found");
        }
        if (txn.get().getStatus() != TransactionStatus.PENDING) {
            throw new IllegalTransactionStateException(
                    "Transaction " + txnId + " is not pending (current: " + txn.get().getStatus() + ")");
        }
        return txn.get();
    }

    public List<SearchUser> searchUser(String query) {
        Pageable pageable = PageRequest.of(0, DEFAULT_PAGE_SIZE);
        Page<User> users = userRepository.searchUsers(query, pageable);
        List<SearchUser> searchUsers = new ArrayList<>();
        for (User user : users) {
            searchUsers.add(new SearchUser(user.getId(), user.getName(), user.getEmail(), user.getPhone()));
        }
        return searchUsers;
    }

    @Transactional
    @CacheEvict(value = "remitters", allEntries = true)
    public AddedRemitter createRemitter(AddRemitter addRemitter) {

        if (userRepository.existsByEmail(addRemitter.getRemitterEmail())) {
            log.error("A user already exists with email {}", addRemitter.getRemitterEmail());
            throw new IllegalArgumentException("A user with this email already exists");
        }

        List<Remitter> conflicts = remitterRepository.findConflicts(
                addRemitter.getRemitterEmail(),
                addRemitter.getRemitterPhone(),
                addRemitter.getAadharNumber(),
                addRemitter.getPanNumber(),
                addRemitter.getRemitterCode());

        if (!conflicts.isEmpty()) {
            int emailConflict = 0;
            int phoneConflict = 0;
            int aadharConflict = 0;
            int panConflict = 0;
            int codeConflict = 0;
            for (Remitter existing : conflicts) {
                if (existing.getRemitterEmail().equals(addRemitter.getRemitterEmail())) {
                    emailConflict++;
                }
                if (existing.getRemitterPhone().equals(addRemitter.getRemitterPhone())) {
                    phoneConflict++;
                }
                if (existing.getRemitterCode().equals(addRemitter.getRemitterCode())) {
                    codeConflict++;
                }
                if (existing.getAadharNumber().equals(addRemitter.getAadharNumber())) {
                    aadharConflict++;
                }
                if (existing.getPanNumber().equals(addRemitter.getPanNumber())) {
                    panConflict++;
                }
            }
            // Throw AFTER the full loop so the message reflects ALL conflicting fields
            throw new IllegalArgumentException("A remitter with this " + (emailConflict > 0 ? "email, " : "")
                    + (phoneConflict > 0 ? "phone number, " : "") + (aadharConflict > 0 ? "aadhar number, " : "")
                    + (panConflict > 0 ? "pan number " : "") + (codeConflict > 0 ? "remitter code " : "")
                    + "already exists");
        }

        String rawPassword = generateRandomPassword();

        Remitter remitter = new Remitter();
        remitter.setOrganizationName(addRemitter.getOrganizationName());
        remitter.setRemitterEmail(addRemitter.getRemitterEmail());
        remitter.setRemitterCode(addRemitter.getRemitterCode());
        remitter.setRemitterPhone(addRemitter.getRemitterPhone());
        remitter.setAllocationLimit(addRemitter.getAllocationLimit());
        remitter.setAadharNumber(addRemitter.getAadharNumber());
        remitter.setPanNumber(addRemitter.getPanNumber());
        remitter.setStatus(addRemitter.getStatus());
        remitter.setPassword(apiService.makePasswordHash(rawPassword));

        Remitter saved = remitterRepository.save(remitter);

        crucialNotificationService.notifyRemitter(
                EssentialActionType.REMITTER_ONBOARDED,
                saved,
                "/remitter/login",
                Map.of("limit", saved.getAllocationLimit() != null ? saved.getAllocationLimit().toString() : "0"));

        log.info("Remitter created successfully with id {}", saved.getRemitterId());
        // write log
        activityLogService.log("adminId", "AdminName", "admin", ActivityType.REMITTER_ADDED,
                saved.getOrganizationName() + " is added by admin", "remitter", saved.getRemitterId(), null);

        return new AddedRemitter(
                saved.getRemitterId(), // loginId — remitter logs in with their email
                rawPassword,
                saved.getRemitterEmail(), // plaintext, returned once so admin can share it
                saved.getRemitterId());
    }

    private String generateRandomPassword() {
        String upper = "ABCDEFGHJKLMNPQRSTUVWXYZ";
        String lower = "abcdefghijkmnopqrstuvwxyz";
        String digits = "23456789";
        String special = "!@#$%^&*";
        String allChars = upper + lower + digits + special;

        SecureRandom random = new SecureRandom();
        List<Character> password = new ArrayList<>();

        // Guarantee at least one of each required character type.
        password.add(upper.charAt(random.nextInt(upper.length())));
        password.add(lower.charAt(random.nextInt(lower.length())));
        password.add(digits.charAt(random.nextInt(digits.length())));
        password.add(special.charAt(random.nextInt(special.length())));

        // Fill the rest randomly to reach 12 characters total.
        for (int i = password.size(); i < 12; i++) {
            password.add(allChars.charAt(random.nextInt(allChars.length())));
        }

        Collections.shuffle(password, random);

        StringBuilder sb = new StringBuilder();
        for (char c : password) {
            sb.append(c);
        }
        return sb.toString();
    }

    @Cacheable(value = "remitters", key = "#pageable")
    public PagedResponse<RemitterResponse> getAllRemitters(Pageable pageable) {

        var remitters = remitterRepository.findAll(pageable);
        var mapped = remitters.map(RemitterResponse::fromEntity);
        return PagedResponse.from(mapped, pageable.getPageNumber(), pageable.getPageSize());
    }

    @Transactional
    @CacheEvict(value = "remitters", allEntries = true)
    public boolean updateRemitter(String id, AddRemitter updateRemitter) {

        Remitter existing = remitterRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Remitter not found with id " + id));

        List<Remitter> conflicts = remitterRepository.findConflicts(
                updateRemitter.getRemitterEmail(),
                updateRemitter.getRemitterPhone(),
                updateRemitter.getAadharNumber(),
                updateRemitter.getPanNumber(),
                updateRemitter.getRemitterCode());

        // A conflict against itself (unchanged fields) is not actually a conflict.
        conflicts.removeIf(r -> r.getRemitterId().equals(id));

        List<String> errors = new ArrayList<>();
        for (Remitter conflict : conflicts) {
            if (conflict.getRemitterEmail().equals(updateRemitter.getRemitterEmail())
                    && !(conflict.getRemitterEmail().equals(existing.getRemitterEmail()))) {
                errors.add("A remitter with this email already exists");
            }
            if (conflict.getRemitterPhone().equals(updateRemitter.getRemitterPhone())
                    && !(conflict.getRemitterPhone().equals(existing.getRemitterPhone()))) {
                errors.add("A remitter with this phone number already exists");
            }
            if (conflict.getAadharNumber().equals(updateRemitter.getAadharNumber())
                    && !(conflict.getAadharNumber().equals(existing.getAadharNumber()))) {
                errors.add("A remitter with this Aadhar number already exists");
            }
            if (conflict.getPanNumber().equals(updateRemitter.getPanNumber())) {
                errors.add("A remitter with this PAN number already exists");
            }
            if (conflict.getRemitterCode().equals(updateRemitter.getRemitterCode())) {
                errors.add("A remitter with this remitter code already exists");
            }
        }

        if (!errors.isEmpty()) {
            throw new DuplicateResourceException(errors);
        }
        if (!existing.getAllocationLimit().equals(updateRemitter.getAllocationLimit())) {
            crucialNotificationService.notifyRemitter(
                    EssentialActionType.LIMIT_UPDATED,
                    existing,
                    "/remitter/dashboard",
                    Map.of("old", existing.getAllocationLimit().toString(), "new",
                            updateRemitter.getAllocationLimit().toString()));
            existing.setAllocationLimit(updateRemitter.getAllocationLimit());
        }

        existing.setOrganizationName(updateRemitter.getOrganizationName());
        existing.setRemitterPhone(updateRemitter.getRemitterPhone());
        existing.setAadharNumber(updateRemitter.getAadharNumber());
        existing.setPanNumber(updateRemitter.getPanNumber());
        existing.setStatus(updateRemitter.getStatus());
        // remitterEmail intentionally left untouched — entity marks it
        // `updatable =
        // false`

        Remitter saved = remitterRepository.save(existing);
        // write log
        activityLogService.log("adminId", "AdminName", "admin", ActivityType.REMITTER_UPDATED,
                "Remitter is updated by admin", "remitter", id, null);

        log.info("Remitter updated successfully with id {}", saved.getRemitterId());

        return true;
    }

    @CacheEvict(value = "remitters", allEntries = true)
    public boolean removeRemitter(String id) {
        if (id == null || id.isBlank()) {
            return false;
        }
        try {
            if (!remitterRepository.existsById(id)) {
                return false;
            }
            remitterRepository.deleteById(id);
            // write log
            activityLogService.log("adminId", "AdminName", "admin", ActivityType.REMITTER_DELETED,
                    "Remitter is removed by admin", "remitter", id, null);
            log.info("Remitter deleted successfully with id {}", id);

            return true;
        } catch (Exception e) {
            log.error("Error while deleting remitter: " + e.getMessage());
            return false;
        }
    }

    @Transactional(readOnly = true)
    @Cacheable(value = "adminUsersReport", key = "#pageable != null ? (T(java.util.Objects).toString(#query, '') + ':' + T(java.util.Objects).toString(#schemeFilter, '') + ':' + #pageable.pageNumber + ':' + #pageable.pageSize + ':' + #pageable.sort) : (T(java.util.Objects).toString(#query, '') + ':' + T(java.util.Objects).toString(#schemeFilter, ''))", condition = "'report'.equalsIgnoreCase(#type) && (#query == null || #query.trim().isEmpty())", sync = true)
    public PagedResponse<AdminUser> getAllUsers(String query, Pageable pageable, String schemeFilter, String type) {

        var allSchemes = schemeFilter == null || schemeFilter.isBlank() || schemeFilter.equalsIgnoreCase("all");
        if (!allSchemes && !general.isValidSchemeId(schemeFilter)) {
            throw new IllegalStateException("Invalid scheme filter provided");
        }
        try {
            var normalizedQuery = query == null ? "" : query.trim();

            var users = (normalizedQuery.isEmpty() && allSchemes)
                    ? userRepository.findByRole(Role.GRAHAK, pageable)
                    : userRepository.findByQueryAndRole(normalizedQuery, schemeFilter, Role.GRAHAK, pageable);
            var mapped = users.map(AdminUser::toAdminUser);
            return PagedResponse.from(mapped, pageable.getPageNumber(), pageable.getPageSize());
        } catch (Exception e) {
            log.error("Error while fetching all users", e);
            throw new IllegalStateException("Failed to fetch users");
        }
    }

    @Transactional(readOnly = true)
    public PagedResponse<IssueResponse> issues(Status status, Pageable pageable) {
        try {
            var issuesPage = supportIssueRepository.findByStatus(status, pageable);
            var mapped = issuesPage.map(IssueResponse::fromEntity);
            return PagedResponse.from(mapped, pageable.getPageNumber(), pageable.getPageSize());
        } catch (Exception e) {
            log.error("Error while fetching issues: " + e.getMessage());
            return null;
        }
    }

    public Map<String, Object> sendReply(String issueId, String reply) {
        try {
            SupportIssue issue = supportIssueRepository.findById(issueId)
                    .orElseThrow(() -> new IllegalArgumentException("Issue not found with id " + issueId));
            User user = userRepository.findById(issue.getSubmitterId())
                    .orElseThrow(
                            () -> new IllegalArgumentException("User not found with id " + issue.getSubmitterId()));
            Reply r = new Reply();
            r.setSupportIssue(issue);
            r.setSenderType(Reply.SenderType.ADMIN);
            r.setText(reply);
            issue.addReply(r);
            issue.setStatus(Status.IN_PROGRESS);
            supportIssueRepository.save(issue);
            crucialNotificationService.notifyUser(EssentialActionType.ISSUE_REPLIED, user, "/dashboard", null);
            return general.response("success", "Reply added successfully", true);
        } catch (Exception e) {
            log.error("Error while adding reply: " + e.getMessage());
            return general.response("error", "Failed to add reply", false);
        }
    }

    public Map<String, Object> markIssueResolved(String id) {
        try {
            SupportIssue issue = supportIssueRepository.findById(id)
                    .orElseThrow(() -> new IllegalArgumentException("Issue not found with id " + id));
            issue.setStatus(Status.CLOSED);
            supportIssueRepository.save(issue);
            activityLogService.log("adminId", "AdminName", "admin", ActivityType.ISSUE_RESOLVED,
                    "Issue is resolved by admin", "support_issue", id, null);
            return general.response("success", "Issue marked as resolved...", true);
        } catch (Exception e) {
            log.error("Error while marking issue resolved: " + e.getMessage());
            return general.response("error", "Failed to mark issue resolved", false);
        }
    }

    @Cacheable(value = "overviewStats", key = "'adminOverview'", unless = "#result == null")
    public Map<String, Object> getOverviewStats() {
        try {
            LocalDateTime since = LocalDateTime.now().minusDays(14);

            BigDecimal totalAUM = userSchemeRepository.findTotalAUM();
            long activeInvestors = userSchemeRepository.countActiveInvestors();
            BigDecimal pendingWithdrawalAmount = transactionRepository.sumPendingWithdrawalAmount();
            long pendingWithdrawalCount = transactionRepository.countPendingWithdrawals();
            long openIssues = supportIssueRepository.countOpenIssues();

            // Daily inflow for the last 14 days
            List<Map<String, Object>> rawInflow = transactionRepository.findDailyInflow(since);
            List<Map<String, Object>> inflowData = rawInflow.stream().map(row -> {
                Map<String, Object> point = new LinkedHashMap<>();
                Object day = row.get("day");
                point.put("day", day != null ? day.toString() : "");
                point.put("amount", row.get("amount"));
                return point;
            }).toList();

            // Withdrawal status breakdown
            List<Map<String, Object>> rawBreakdown = transactionRepository.findStatusBreakdown();
            Map<String, Object> statusBreakdown = new LinkedHashMap<>();
            for (Map<String, Object> row : rawBreakdown) {
                statusBreakdown.put(String.valueOf(row.get("status")), row.get("count"));
            }

            // Per-scheme AUM
            List<Map<String, Object>> schemeAUM = userSchemeRepository.findSchemeAumBreakdown().stream().map(row -> {
                Map<String, Object> point = new java.util.LinkedHashMap<>();
                point.put("schemeName", row.get("schemeName"));
                point.put("aum", row.get("aum"));
                return point;
            }).toList();

            List<Map<String, Object>> health = getSystemHealth();
            Map<String, Object> result = new java.util.LinkedHashMap<>();
            result.put("totalAUM", totalAUM);
            result.put("activeInvestors", activeInvestors);
            result.put("pendingWithdrawalAmount", pendingWithdrawalAmount);
            result.put("pendingWithdrawalCount", pendingWithdrawalCount);
            result.put("openIssues", openIssues);
            result.put("inflowData", inflowData);
            result.put("statusBreakdown", statusBreakdown);
            result.put("schemeAUM", schemeAUM);
            result.put("health", health);
            return result;
        } catch (Exception e) {
            log.error("Error while fetching overview stats: " + e.getMessage());
            return null;
        }

    }

    public List<Map<String, Object>> getSystemHealth() {
        // Real database check
        boolean dbUp;
        try (Connection connection = dataSource.getConnection()) {
            dbUp = connection.isValid(2);
        } catch (SQLException | RuntimeException e) {
            dbUp = false;
        }

        // Connection pool
        HikariPoolMXBean connectionPool = dataSource.getHikariPoolMXBean();
        int activeConnections = connectionPool.getActiveConnections();
        int idleConnections = connectionPool.getIdleConnections();
        int waitingThreads = connectionPool.getThreadsAwaitingConnection();
        int maxConnections = dataSource.getMaximumPoolSize();
        double poolLoadPercent = (double) activeConnections * 100 / maxConnections;

        // API metrics
        ApiRequestMetrics.Snapshot apiMetrics = apiRequestMetrics.snapshot();
        double errorRate = apiMetrics.serverErrorRatePercent();

        // JVM heap memory
        MemoryUsage heap = ManagementFactory.getMemoryMXBean().getHeapMemoryUsage();
        long heapMax = heap.getMax() > 0 ? heap.getMax() : heap.getCommitted();
        double heapPercent = (double) heap.getUsed() * 100 / heapMax;

        // Disk space (change "." to your data or log directory if needed)
        File disk = new File(".");
        long diskTotal = disk.getTotalSpace();
        long diskFree = disk.getUsableSpace();
        double diskUsedPercent = diskTotal > 0
                ? (double) (diskTotal - diskFree) * 100 / diskTotal
                : 0;

        return List.of(
                healthItem("Database", dbUp ? "Connected" : "Down", dbUp ? "ok" : "warn"),
                healthItem("DB pool load",
                        String.format(Locale.ROOT, "%.0f%%", poolLoadPercent),
                        poolLoadPercent >= 80 ? "warn" : "ok"),
                healthItem("DB connections (active/idle/max)",
                        activeConnections + " / " + idleConnections + " / " + maxConnections,
                        activeConnections >= maxConnections ? "warn" : "ok"),
                healthItem("DB threads waiting",
                        String.valueOf(waitingThreads),
                        waitingThreads > 0 ? "warn" : "ok"),
                healthItem("API latency (5m avg)",
                        apiMetrics.requestCount() == 0
                                ? "No requests"
                                : String.format(Locale.ROOT, "%.0f ms", apiMetrics.averageLatencyMillis()),
                        apiMetrics.averageLatencyMillis() >= 1000 ? "warn" : "ok"),
                healthItem("API error rate (5xx)",
                        String.format(Locale.ROOT, "%.1f%% (%d/%d)", errorRate,
                                apiMetrics.serverErrorCount(), apiMetrics.requestCount()),
                        errorRate >= 5 ? "warn" : "ok"),
                healthItem("API requests / min (5m)",
                        String.format(Locale.ROOT, "%.1f/min", apiMetrics.requestsPerMinute()),
                        "ok"),
                healthItem("JVM heap memory",
                        String.format(Locale.ROOT, "%.0f%% (%d / %d MB)", heapPercent,
                                heap.getUsed() / (1024 * 1024), heapMax / (1024 * 1024)),
                        heapPercent >= 85 ? "warn" : "ok"),
                healthItem("Disk space",
                        diskTotal > 0
                                ? String.format(Locale.ROOT, "%.0f%% used (%.1f GB free)",
                                        diskUsedPercent, diskFree / (1024.0 * 1024 * 1024))
                                : "Unknown",
                        diskTotal == 0 || diskUsedPercent >= 85 ? "warn" : "ok"),
                healthItem("Backend uptime",
                        formatUptime(ManagementFactory.getRuntimeMXBean().getUptime()),
                        "ok"));
    }

    private Map<String, Object> healthItem(String label, String value, String status) {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("label", label);
        item.put("value", value);
        item.put("status", status);
        return item;
    }

    private String formatUptime(long uptimeMillis) {
        long totalMinutes = uptimeMillis / 60_000;
        long days = totalMinutes / (24 * 60);
        long hours = (totalMinutes % (24 * 60)) / 60;
        long minutes = totalMinutes % 60;
        return String.format(Locale.ROOT, "%dd %dh %dm", days, hours, minutes);
    }
    // pending--------------------------------------------------------------------------------------------------------

    // @Cacheable(value = "adminDashboard", key = "#range ?: 'default'")
    // @Transactional(readOnly = true)
    // public Map<String, Object> adminDashboard(String range) {
    // Page<WithdrawalRequest> withdrawals =
    // withdrawalRequestRepository.findAllByOrderByCreatedAtDesc(pageable("1"));
    // Page<SupportIssue> issues = supportIssueRepository.findAll(pageable("1"));
    // Page<FundraiserCode> codes = fundraiserCodeRepository.findAll(pageable("1"));
    // Page<User> users = userRepository.findAll(pageable("1"));

    // Map<String, Object> data = new LinkedHashMap<>();
    // data.put("range", range);
    // data.put("summary", Map.of(
    // "totalUsers", userRepository.count(),
    // "activeUsers", userRepository.countByActive(true),
    // "activeRemitters", remitterRepository.countActive(),
    // "pendingRemitters", remitterRepository.countPending(),
    // "pendingWithdrawals",
    // withdrawalRequestRepository.countByStatus(WithdrawalStatus.PENDING),
    // "openIssues", supportIssueRepository.countOpenIssues(),
    // "successfulVolume",
    // transactionRepository.sumSuccessfulAmountBetween(LocalDateTime.now().minusDays(30),
    // LocalDateTime.now())));
    // data.put("inflowData", inflowData());
    // data.put("withdrawals",
    // withdrawals.getContent().stream().map(this::toWithdrawalView).toList());
    // data.put("issues",
    // issues.getContent().stream().map(this::toIssueView).toList());
    // data.put("codes",
    // codes.getContent().stream().map(this::toFundraiserCodeView).toList());
    // data.put("eventTemplates", eventTemplates());
    // data.put("names", users.getContent().stream().map(User::getName).toList());
    // return general.response("ok", "Admin dashboard data fetched", data);
    // }

    @CacheEvict(value = { "adminDashboard", "issues" }, allEntries = true)
    @Transactional
    public Map<String, Object> resolveIssue(String issueId) {
        Optional<SupportIssue> issueOpt = supportIssueRepository.findById(issueId);
        if (issueOpt.isEmpty()) {
            return general.response("error", "Issue not found", Map.of("id", issueId));
        }

        SupportIssue issue = issueOpt.get();
        issue.setStatus(SupportIssue.Status.RESOLVED);
        issue.setResolvedAt(LocalDateTime.now());
        return general.response("success", "Issue resolved", toIssueView(supportIssueRepository.save(issue)));
    }

    @Cacheable(cacheNames = "schemeAuditSummary", key = "'page:' + #offset + ':size:' + #limit", unless = "#result == null")
    public PagedResponse<SchemeAuditProjection> findDistinctSchemeIdAndNameFromAudit(int offset, int limit) {
        int safeOffset = Math.max(0, offset);
        int safeLimit = Math.max(1, Math.min(limit, 100)); // guard against unbounded page sizes

        List<SchemeAuditProjection> items = schemeAuditRepository
                .findGroupedAuditRows(safeOffset, safeLimit)
                .stream()
                .map(SchemeAuditProjection::toDto)
                .toList();

        long totalElements = schemeAuditRepository.countGroupedAuditRows();
        return PagedResponse.from(items, safeOffset, safeLimit, totalElements);
    }

    @Cacheable(value = "schemeUpdateHistory", key = "#schemeId + '-' + #offset + '-' + #limit")
    @Transactional(readOnly = true)
    public PagedResponse<SchemeUpdateHistory> getSelectedSchemeHistory(String schemeId, int offset, int limit) {
        Revisions<Integer, Scheme> revisions = schemeRepository.findRevisions(schemeId);
        List<SchemeUpdateHistory> schemeUpdateHistories = revisions.stream().map(r -> SchemeUpdateHistory.fromEntity(r))
                .toList();
        return PagedResponse.from(schemeUpdateHistories, offset, limit);

    }

    @Transactional(readOnly = true)
    @Cacheable(value = "nearMaturityUsers", key = "#days")
    public PagedResponse<NearMaturityUserSchemeResponse> getNearMaturityUser(String query, int days,
            Pageable pageable) {
        if (query == null || query.trim().isEmpty()) {
            query = "";
        }
        LocalDate maturityCutoff = LocalDate.now().plusDays(days);
        List<UserScheme> rawUsers = userSchemeRepository.debugDateStatus(maturityCutoff,
                List.of(UserSchemeStatus.WITHDRAWN, UserSchemeStatus.SETTLED, UserSchemeStatus.PENDING));
        List<NearMaturityUserSchemeResponse> mapped = rawUsers.stream()
                .map(NearMaturityUserSchemeResponse::fromUserScheme).toList();
        return PagedResponse.from(mapped, pageable.getPageNumber(), pageable.getPageSize());
    }

    @Transactional(readOnly = true)
    public PagedResponse<PensionProfitDueResponse> getDuePensionProfits(
            String query, int days, Pageable pageable) {
        String normalizedQuery = query == null ? "" : query.trim();
        // String normalizedQuery ="";
        LocalDate today = general.getCurrentDate();
        return PagedResponse.from(
                profitLedgerRepository.findDuePensionProfits(
                        today, today.plusDays(days), normalizedQuery, pageable),
                pageable.getPageNumber(),
                pageable.getPageSize());
    }

    @Transactional
    public Map<String, Object> markPensionProfitPaid(Long ledgerId) {
        if (ledgerId == null || ledgerId <= 0) {
            log.warn("Failed to mark profit paid: Invalid ledgerId provided -> {}", ledgerId);
            return general.response("error", "Invalid pension profit entry", null);
        }

        UserSchemeProfitLedger entry = profitLedgerRepository.findByIdForUpdate(ledgerId).orElse(null);
        if (entry == null) {
            log.warn("Failed to mark profit paid: Ledger entry not found for ID -> {}", ledgerId);
            return general.response("error", "Pension profit entry not found", null);
        }

        String planType = entry.getUserScheme().getScheme().getPlanType();

        // Fixed: Must use && so it fails only if it is NEITHER pension NOR a valid FD
        // condition
        boolean isPension = "PENSION".equalsIgnoreCase(planType);
        boolean isFdNonMaturity = "FD".equalsIgnoreCase(planType)
                && !entry.getProfitDate().equals(entry.getUserScheme().getMaturityDate());

        if (!isPension && !isFdNonMaturity) {
            log.warn("Failed to mark profit paid: Invalid plan type '{}' for ledger ID -> {}", planType, ledgerId);
            return general.response("error", "Pension profit entry not found or invalid plan type", null);
        }

        if (entry.isPaid()) {
            log.info("Profit ledger ID {} is already marked as paid", ledgerId);
            return general.response("success", "Pension profit is already marked as paid", null);
        }

        if (entry.getProfitDate().isAfter(general.getCurrentDate())) {
            log.warn(
                    "Failed to mark profit paid: Profit date {} is in the future (Current date: {}) for ledger ID -> {}",
                    entry.getProfitDate(), general.getCurrentDate(), ledgerId);
            return general.response("error", "Pension profit is not due yet", null);
        }

        entry.setPaid(true);
        profitLedgerRepository.save(entry);

        log.info("Successfully marked profit ledger ID {} as paid", ledgerId);
        return general.response("success", "Pension profit marked as paid", null);
    }

    @Transactional
    public Map<String, Object> settleMaturedScheme(
            String userSchemeId,
            MaturitySettlementRequest request,
            MultipartFile proof) {
        if (request == null || userSchemeId == null || userSchemeId.isBlank()) {
            return general.response("error", "Invalid settlement request", null);
        }

        boolean sendToRemitter = "SEND_TO_REMITTER".equals(request.action());
        boolean markDone = "MARK_DONE".equals(request.action());
        if (!sendToRemitter && !markDone) {
            return general.response("error", "Choose a valid settlement action", null);
        }
        if (request.settlementType() == null
                || !Set.of("FULL", "PARTIAL", "PROFIT_ONLY").contains(request.settlementType())) {
            return general.response("error", "Choose a valid settlement amount type", null);
        }

        UserScheme userScheme = userSchemeRepository.findByUserSchemeIdForUpdate(userSchemeId).orElse(null);
        if (userScheme == null) {
            return general.response("error", "Scheme not found", null);
        }
        if (userScheme.getStatus() == UserSchemeStatus.SETTLEMENT_PENDING) {
            return general.response("error", "This scheme is already assigned to a remitter", null);
        }
        Transaction requestedTransaction = null;
        UserSchemeReedemLedger requestedRedemption = null;
        if (request.transactionId() != null && !request.transactionId().isBlank()) {
            requestedTransaction = transactionRepository.findByTxnId(request.transactionId()).orElse(null);
            if (requestedTransaction == null
                    || requestedTransaction.getStatus() != TransactionStatus.PENDING
                    || requestedTransaction.getUserScheme() == null
                    || !userSchemeId.equals(requestedTransaction.getUserScheme().getUserSchemeId())
                    || (requestedTransaction.getType() != TransactionType.AGGRESSIVE_WITHDRAWAL
                            && requestedTransaction.getType() != TransactionType.MATURITY_WITHDRAWAL)) {
                return general.response("error", "The withdrawal request is no longer available to settle", null);
            }
            Transaction sourceTransaction = requestedTransaction;
            requestedRedemption = userScheme.getReedemLedger().stream()
                    .filter(ledger -> ledger.getStatus() == ReedeemStatus.REQUESTED
                            && ledger.getRedeemAmount() != null
                            && ledger.getRedeemAmount().compareTo(sourceTransaction.getAmount()) == 0)
                    .max(Comparator.comparing(UserSchemeReedemLedger::getId,
                            Comparator.nullsFirst(Long::compareTo)))
                    .orElse(null);
            UserSchemeReedemLedger sourceRedemption = requestedRedemption;
            boolean hasOtherOutstandingRedemption = userScheme.getReedemLedger().stream()
                    .anyMatch(ledger -> (ledger.getStatus() == ReedeemStatus.REQUESTED
                            || ledger.getStatus() == ReedeemStatus.IN_PROGRESS)
                            && (sourceRedemption == null
                                    || !ledger.getId().equals(sourceRedemption.getId())));
            if (requestedRedemption == null || hasOtherOutstandingRedemption) {
                return general.response("error", "Resolve the existing pending redemption before settling this scheme",
                        null);
            }
        }
        if (userScheme.getStatus() != UserSchemeStatus.MATURED
                && !(requestedTransaction != null && userScheme.getStatus() == UserSchemeStatus.WITHDRAWN)) {
                    // System.out.println("status is: "+ userScheme.getStatus());
            return general.response("error", "Only matured schemes can be settled", null);
        }
        boolean hasOutstandingRedemption = requestedTransaction == null
                && userScheme.getReedemLedger().stream()
                        .anyMatch(ledger -> ledger.getStatus() == ReedeemStatus.REQUESTED
                                || ledger.getStatus() == ReedeemStatus.IN_PROGRESS);
        if (hasOutstandingRedemption) {
            return general.response(
                    "error", "Resolve the existing pending redemption before settling this scheme", null);
        }

        User user = userScheme.getUser();
        Remitter remitter = null;
        if (sendToRemitter) {
            if (request.remitterId() == null || request.remitterId().isBlank()) {
                return general.response("error", "Select a remitter", null);
            }
            remitter = remitterRepository.findByRemitterId(request.remitterId()).orElse(null);
            if (remitter == null || !Boolean.TRUE.equals(remitter.getStatus())) {
                return general.response("error", "The selected remitter is unavailable", null);
            }
            if (user.getBankDetails() == null) {
                return general.response("error", "The user must add bank details before a remitter can be assigned",
                        null);
            }
        }

        String paymentMode = null;
        String transactionRef = null;
        String receivedBy = null;
        if (markDone) {
            if (request.paymentMode() == null) {
                return general.response("error", "Select a payment mode", null);
            }
            paymentMode = request.paymentMode().trim().toUpperCase(Locale.ROOT);
            if (!SETTLEMENT_PAYMENT_MODES.contains(paymentMode)) {
                return general.response("error", "Select a valid payment mode", null);
            }
            if (request.paymentDate() == null || request.paymentDate().isAfter(LocalDate.now(IST))) {
                return general.response("error", "Enter a valid payment date no later than today", null);
            }
            if (proof == null || proof.isEmpty()
                    || !SETTLEMENT_PROOF_TYPES.contains(proof.getContentType())
                    || proof.getSize() > MAX_SETTLEMENT_PROOF_BYTES) {
                return general.response("error", "Upload a JPG, PNG, WEBP, or PDF proof under 3 MB", null);
            }
            if ("CASH".equals(paymentMode)) {
                receivedBy = request.receivedBy() == null ? "" : request.receivedBy().trim();
                if (receivedBy.length() < 2 || receivedBy.length() > 100) {
                    return general.response("error", "Enter the name of the person who received the cash", null);
                }
            } else {
                transactionRef = request.transactionRef() == null ? "" : request.transactionRef().trim();
                if (transactionRef.length() < 4 || transactionRef.length() > 100) {
                    return general.response("error", "Enter a valid transaction / UTR reference", null);
                }
            }
            if (request.remarks() != null && request.remarks().length() > 300) {
                return general.response("error", "Remarks cannot exceed 300 characters", null);
            }
        }

        BigDecimal settleable = general.calculateMaturityAmount(userScheme);
        if (settleable == null || settleable.compareTo(BigDecimal.ZERO) <= 0) {
            return general.response("error", "There is no amount available to settle", null);
        }
        BigDecimal amount;
        String settlementType = request.settlementType();
        if ("FULL".equals(settlementType)) {
            amount = settleable;
        } else if ("PARTIAL".equals(settlementType)) {
            if (request.amount() == null || request.amount().compareTo(BigDecimal.ZERO) <= 0
                    || request.amount().compareTo(settleable) > 0) {
                return general.response("error", "Enter a partial amount within the available balance", null);
            }
            try {
                amount = request.amount().setScale(2, java.math.RoundingMode.UNNECESSARY);
            } catch (ArithmeticException e) {
                return general.response("error", "Settlement amount cannot have more than two decimal places", null);
            }
        } else {
            BigDecimal totalProfit = general.countProfit(userScheme.getProfitLedger());
            BigDecimal redeemedInterest = "PENSION".equalsIgnoreCase(userScheme.getScheme().getPlanType())
                    ? general.countPensionInterestRedeemed(userScheme)
                    : general.countReedem(userScheme.getReedemLedger());
            amount = totalProfit.subtract(redeemedInterest).max(BigDecimal.ZERO);
            if (!"PENSION".equalsIgnoreCase(userScheme.getScheme().getPlanType())) {
                amount = amount.min(settleable);
            }
            if (amount.compareTo(BigDecimal.ZERO) <= 0) {
                return general.response("error", "There is no profit available to settle", null);
            }
        }
        if (amount.compareTo(settleable) == 0 && !"PROFIT_ONLY".equals(settlementType)) {
            settlementType = "FULL";
        }

        Transaction transaction = requestedTransaction == null ? new Transaction() : requestedTransaction;
        transaction.setUser(user);
        transaction.setUserScheme(userScheme);
        transaction.setSchemeName(userScheme.getScheme().getSchemeName());
        transaction.setAmount(amount);
        transaction.setBankDetails(user.getBankDetails());
        if (requestedTransaction == null) {
            transaction.setType(TransactionType.MATURITY_WITHDRAWAL);
        }
        transaction.setSettlementType(settlementType);

        UserSchemeReedemLedger ledger = requestedRedemption == null
                ? new UserSchemeReedemLedger()
                : requestedRedemption;
        ledger.setUserScheme(userScheme);
        ledger.setRedeemAmount(amount);
        ledger.setRedeemDate(LocalDate.now(IST));
        ledger.setRedeemType(switch (settlementType) {
            case "PARTIAL" -> RedeemType.PARTIAL_REDEEM;
            case "PROFIT_ONLY" -> RedeemType.INTEREST_REDEEM;
            default -> RedeemType.MATURITY_WITHDRAWAL;
        });

        if (sendToRemitter) {
            transaction.setRemitter(remitter);
            transaction.setStatus(TransactionStatus.PROCESSED);
            ledger.setStatus(ReedeemStatus.IN_PROGRESS);
            userScheme.setStatus(UserSchemeStatus.SETTLEMENT_PENDING);
        } else {
            String proofUrl = localFileStorageService.store(proof, "settlements/" + userSchemeId);
            if (proofUrl == null || proofUrl.isBlank()) {
                return general.response("error", "Payment proof could not be stored", null);
            }
            try {
                transaction.setStatus(TransactionStatus.SUCCESS);
                transaction.setProofUrl(proofUrl);
                transaction.setPaymentMode(paymentMode);
                transaction.setTransactionReference(transactionRef);
                transaction.setPaymentRecipient(receivedBy);
                transaction.setSettlementRemarks(
                        request.remarks() == null || request.remarks().isBlank()
                                ? null
                                : request.remarks().trim());
                transaction.setSettlementDate(request.paymentDate().atStartOfDay());
                ledger.setStatus(ReedeemStatus.COMPLETED);
                userScheme.setStatus("FULL".equals(settlementType)
                        ? UserSchemeStatus.SETTLED
                        : UserSchemeStatus.MATURED);
                if (requestedRedemption == null) {
                    userScheme.getReedemLedger().add(ledger);
                }
                userSchemeRepository.save(userScheme);
                Transaction saved = transactionRepository.save(transaction);
                try {
                    crucialNotificationService.notifyAllForEssentialAction(
                            EssentialActionType.WITHDRAWAL_DISBURSED,
                            user,
                            List.of(),
                            null,
                            "/dashboard/transactions",
                            Map.of("amount", amount.toString(), "txnId", saved.getId()));
                } catch (RuntimeException notificationError) {
                    log.error("Settlement saved but notification could not be dispatched. userSchemeId={}",
                            userSchemeId, notificationError);
                }
                return general.response(
                        "success", "Scheme marked as settled", AdminTransactionResponse.fromEntity(saved));
            } catch (RuntimeException e) {
                try {
                    localFileStorageService.delete(proofUrl);
                } catch (RuntimeException cleanupError) {
                    log.error("Could not remove settlement proof after failed save for userSchemeId={}",
                            userSchemeId, cleanupError);
                }
                throw e;
            }
        }

        if (requestedRedemption == null) {
            userScheme.getReedemLedger().add(ledger);
        }
        userSchemeRepository.save(userScheme);
        Transaction saved = transactionRepository.save(transaction);
        try {
            crucialNotificationService.notifyAllForEssentialAction(
                    EssentialActionType.WITHDRAWAL_APPROVED,
                    user,
                    List.of(),
                    remitter,
                    "/dashboard/transactions",
                    Map.of("amount", amount.toString(), "txnId", saved.getId()));
        } catch (RuntimeException notificationError) {
            log.error("Payout assigned but notification could not be dispatched. userSchemeId={}",
                    userSchemeId, notificationError);
        }
        return general.response(
                "success", "Payout assigned to remitter", AdminTransactionResponse.fromEntity(saved));
    }

    public UserFullDetails userProfile(String userId) {
        User u = userRepository.findUserFullDetails(userId);
        if (u == null) {
            return null;
        }
        return UserFullDetails.fromEntity(u);
    }

    @Transactional
    public Map<String, Object> updateUserProfile(String userId, AdminUserProfileUpdateRequest request) {
        User user = userRepository.findUserFullDetails(userId);
        if (user == null) {
            return general.response("error", "User not found", Map.of("userId", userId));
        }

        String name = request.name() == null ? "" : request.name().trim();
        String phone = request.phone() == null ? "" : request.phone().trim();
        String aadhaarNo = request.aadharNo() == null ? "" : request.aadharNo().trim();
        String guardianName = request.guardianName() == null ? "" : request.guardianName().trim();
        String guardianRelation = request.guardianRelation() == null ? "" : request.guardianRelation().trim();
        String bankName = request.bankName() == null ? "" : request.bankName().trim();
        String accountNumber = request.accountNumber() == null ? "" : request.accountNumber().trim();
        String ifscCode = request.ifscCode() == null ? "" : request.ifscCode().trim().toUpperCase();
        String accountHolderName = request.accountHolderName() == null ? "" : request.accountHolderName().trim();

        if (name.isEmpty() || !phone.matches("^\\d{10}$")) {
            return general.response("error", "Name and a valid 10-digit phone number are required", null);
        }
        if (!aadhaarNo.isEmpty() && !aadhaarNo.matches("^\\d{12}$")) {
            return general.response("error", "Aadhaar number must contain 12 digits", null);
        }
        if ((guardianName.isEmpty()) != (guardianRelation.isEmpty())) {
            return general.response("error", "Guardian name and relation must both be provided", null);
        }
        boolean anyBankDetail = !bankName.isEmpty() || !accountNumber.isEmpty()
                || !ifscCode.isEmpty() || !accountHolderName.isEmpty();
        boolean allBankDetails = !bankName.isEmpty() && accountNumber.matches("^\\d{9,18}$")
                && ifscCode.matches("^[A-Z]{4}0[A-Z0-9]{6}$")
                && accountHolderName.matches("^[A-Za-z][A-Za-z\\s.'-]{1,49}$");
        if (anyBankDetail && !allBankDetails) {
            return general.response("error", "Enter all bank details using valid formats, or clear all bank fields",
                    null);
        }

        user.setName(name);
        user.setPhone(phone);
        user.setDob(request.dob());
        user.setMaritalStatus(request.maritalStatus() == null ? "" : request.maritalStatus().trim());
        user.setAadharNo(aadhaarNo);
        user.setAddress(request.address() == null ? "" : request.address().trim());
        if (request.active() != null) {
            user.setActive(request.active());
        }

        if (guardianName.isEmpty()) {
            user.setGuardian(null);
        } else {
            Guardian guardian = user.getGuardian();
            if (guardian == null) {
                guardian = new Guardian();
                guardian.setUser(user);
                user.setGuardian(guardian);
            }
            guardian.setName(guardianName);
            guardian.setRelation(guardianRelation);
        }

        if (!anyBankDetail) {
            user.setBankDetails(null);
        } else {
            BankDetails bankDetails = user.getBankDetails();
            if (bankDetails == null) {
                bankDetails = new BankDetails();
                bankDetails.setUser(user);
                user.setBankDetails(bankDetails);
            }
            bankDetails.setBankName(bankName);
            bankDetails.setAccountNumber(accountNumber);
            bankDetails.setIfscCode(ifscCode);
            bankDetails.setAccountHolderName(accountHolderName);
        }

        userRepository.save(user);
        return general.response("success", "User profile updated", UserFullDetails.fromEntity(user));
    }

    // @Cacheable(value = "remitters", key = "#page ?: 'default'")
    // @Transactional(readOnly = true)
    // public Map<String, Object> remitters(String page) {
    // Page<Remitter> remitters = remitterRepository.findAll(pageable(page));
    // Map<String, Object> data = paginatedMeta(remitters);
    // data.put("items",
    // remitters.getContent().stream().map(this::toRemitterView).toList());
    // return general.response("ok", "Remitters fetched", data);
    // }

    // @CacheEvict(value = { "adminDashboard", "remitters" }, allEntries = true)
    // @Transactional
    // public Map<String, Object> createRemitter(Map<String, Object> payload) {
    // String email = firstString(payload, "remitterEmail", "email");
    // String phone = firstString(payload, "remitterPhone", "phone");
    // String name = firstString(payload, "remitterName", "name",
    // "organizationName");

    // if (email == null || phone == null || name == null) {
    // return general.response("error", "remitterName, remitterEmail, and
    // remitterPhone are required", Map.of());
    // }
    // if (userRepository.existsByEmail(email) ||
    // userRepository.existsByPhone(phone)) {
    // return general.response("error", "Remitter user already exists",
    // Map.of("email", email, "phone", phone));
    // }

    // User user = new User();
    // user.setName(name);
    // user.setEmail(email);
    // user.setPhone(phone);
    // user.setPasswordHash(firstString(payload, "password", "passwordHash") != null
    // ? firstString(payload, "password", "passwordHash")
    // : "ChangeMe@123");
    // user.setRole(User.Role.REMITTER);
    // user = userRepository.save(user);

    // Remitter remitter = new Remitter();
    // remitter.setUser(user);
    // remitter.setOrganizationName(name);
    // remitter.setPanNumber(firstString(payload, "panNumber"));
    // // remitter.setGstNumber(firstString(payload, "gstNumber"));
    // remitter.setStatus(Remitter.Status.ACTIVE);
    // remitter = remitterRepository.save(remitter);

    // String trackerCode = firstString(payload, "trackerCode", "code");
    // if (trackerCode != null) {
    // FundraiserCode code = new FundraiserCode();
    // code.setRemitter(remitter);
    // code.setCode(trackerCode);
    // code.setDescription("Default tracker for " + name);
    // code.setUsageLimit(intValue(payload.get("allocationLimit"), 1));
    // fundraiserCodeRepository.save(code);
    // }

    // return general.response("ok", "Remitter created", toRemitterView(remitter));
    // }

    // @Cacheable(value = "fundraiserCodes", key = "#page ?: 'default'")
    // @Transactional(readOnly = true)
    // public Map<String, Object> fundraiserCodes(String page) {
    // Page<FundraiserCode> codes =
    // fundraiserCodeRepository.findAll(pageable(page));
    // Map<String, Object> data = paginatedMeta(codes);
    // data.put("items",
    // codes.getContent().stream().map(this::toFundraiserCodeView).toList());
    // return general.response("ok", "Fundraiser codes fetched", data);
    // }

    // @CacheEvict(value = { "adminDashboard", "fundraiserCodes" }, allEntries =
    // true)
    // @Transactional
    // public Map<String, Object> createFundraiserCode(Map<String, Object> payload)
    // {
    // String codeValue = firstString(payload, "code", "trackerCode");
    // String remitterId = firstString(payload, "remitterId");
    // if (codeValue == null || remitterId == null) {
    // return general.response("error", "code and remitterId are required",
    // Map.of());
    // }
    // if (fundraiserCodeRepository.existsByCode(codeValue)) {
    // return general.response("error", "Fundraiser code already exists",
    // Map.of("code", codeValue));
    // }

    // Optional<Remitter> remitterOpt = remitterRepository.findById(remitterId);
    // if (remitterOpt.isEmpty()) {
    // return general.response("error", "Remitter not found", Map.of("remitterId",
    // remitterId));
    // }

    // FundraiserCode code = new FundraiserCode();
    // code.setRemitter(remitterOpt.get());
    // code.setCode(codeValue);
    // code.setDescription(firstString(payload, "description"));
    // code.setUsageLimit(intValue(payload.get("usageLimit"), 1));
    // return general.response("ok", "Fundraiser code created",
    // toFundraiserCodeView(fundraiserCodeRepository.save(code)));
    // }

    // private List<Map<String, Object>> inflowData() {
    // LocalDateTime now = LocalDateTime.now();
    // DateTimeFormatter formatter = DateTimeFormatter.ofPattern("MMM d");
    // return java.util.stream.IntStream.rangeClosed(0, 13)
    // .mapToObj(daysAgo -> {
    // LocalDateTime day = now.minusDays(13L - daysAgo);
    // LocalDateTime start = day.toLocalDate().atStartOfDay();
    // LocalDateTime end = start.plusDays(1).minusNanos(1);
    // return Map.<String, Object>of(
    // "day", formatter.format(day),
    // "amount", transactionRepository.sumSuccessfulAmountBetween(start, end));
    // })
    // .toList();
    // }

    private List<Map<String, Object>> eventTemplates() {
        return List.of(
                Map.of("type", "deposit", "text", "deposited", "amountRange", List.of(5000, 60000)),
                Map.of("type", "withdrawal", "text", "requested a withdrawal of", "amountRange", List.of(3000, 40000)),
                Map.of("type", "signup", "text", "created a new account"),
                Map.of("type", "kyc", "text", "completed KYC verification"),
                Map.of("type", "referral", "text", "joined via fundraiser code"));
    }

    private Map<String, Object> toIssueView(SupportIssue issue) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("id", issue.getId());
        data.put("subject", issue.getTitle());
        data.put("title", issue.getTitle());
        data.put("message", issue.getDescription());
        data.put("priority", issue.getPriority().name().toLowerCase());
        data.put("status", issue.getStatus().name().toLowerCase());
        data.put("createdAt", issue.getCreatedAt());
        data.put("resolvedAt", issue.getResolvedAt());
        return data;
    }

    // private Map<String, Object> toFundraiserCodeView(FundraiserCode code) {
    // BigDecimal raised = code.getRemitter() != null
    // ?
    // transactionRepository.sumSuccessfulAmountByRemitter(code.getRemitter().getId())
    // : BigDecimal.ZERO;
    // Map<String, Object> data = new LinkedHashMap<>();
    // data.put("id", code.getId());
    // data.put("code", code.getCode());
    // data.put("owner", code.getRemitter().getOrganizationName());
    // data.put("raised", raised);
    // data.put("goal", code.getUsageLimit());
    // data.put("referrals", code.getUsageCount());
    // data.put("status", code.isActive() ? "active" : "paused");
    // data.put("description", code.getDescription());
    // data.put("expiresAt", code.getExpiresAt());
    // return data;
    // }

    private Map<String, Object> toRemitterView(AddRemitter remitter) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("name", remitter.getOrganizationName());
        data.put("organizationName", remitter.getOrganizationName());
        data.put("email", remitter.getRemitterEmail());
        data.put("phone", remitter.getRemitterPhone());
        // data.put("gstNumber", remitter.getGstNumber());
        data.put("panNumber", remitter.getPanNumber());
        // data.put("status", remitter.getRemitterStatus());
        return data;
    }

    private Map<String, Object> paginatedMeta(Page<?> page) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("currentPage", page.getNumber() + 1);
        data.put("totalPages", page.getTotalPages());
        data.put("totalItems", page.getTotalElements());
        return data;
    }

    private Pageable pageable(String page) {
        int safePage = 1;
        try {
            if (page != null && !page.isBlank()) {
                safePage = Integer.parseInt(page);
            }
        } catch (NumberFormatException ignored) {
            safePage = 1;
        }
        return PageRequest.of(Math.max(safePage, 1) - 1, DEFAULT_PAGE_SIZE, Sort.by(Sort.Direction.DESC, "createdAt"));
    }

    private Optional<WithdrawalStatus> parseWithdrawalStatus(String status) {
        try {
            return status == null || status.isBlank()
                    ? Optional.empty()
                    : Optional.of(WithdrawalStatus.valueOf(status.trim().toUpperCase()));
        } catch (IllegalArgumentException ex) {
            return Optional.empty();
        }
    }

    private Optional<SupportIssue.Status> parseIssueStatus(String status) {
        try {
            return status == null || status.isBlank()
                    ? Optional.empty()
                    : Optional.of(SupportIssue.Status.valueOf(status.trim().toUpperCase()));
        } catch (IllegalArgumentException ex) {
            return Optional.empty();
        }
    }

    private String firstString(Map<String, Object> payload, String... keys) {
        for (String key : keys) {
            String value = stringValue(payload.get(key));
            if (value != null) {
                return value;
            }
        }
        return null;
    }

    private String stringValue(Object value) {
        if (value == null) {
            return null;
        }
        String text = value.toString().trim();
        return text.isEmpty() ? null : text;
    }

    private int intValue(Object value, int fallback) {
        if (value == null) {
            return fallback;
        }
        try {
            return Math.max(1, new BigDecimal(value.toString()).intValue());
        } catch (NumberFormatException ex) {
            return fallback;
        }
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getAdminNotifications(int page, int size) {
        Pageable pageable = PageRequest.of(Math.max(0, page - 1), size > 0 ? size : DEFAULT_PAGE_SIZE,
                Sort.by("createdAt").descending());
        Page<Notification> result = notificationRepository.findByReceiverType(ReceiverType.Admin, pageable);
        long unreadCount = notificationRepository.countByReceiverTypeAndRead(ReceiverType.Admin, false);

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("currentPage", page);
        data.put("totalPages", result.getTotalPages());
        data.put("totalItems", result.getTotalElements());
        data.put("unreadCount", unreadCount);
        data.put("items", result.getContent().stream().map(this::toAdminNotificationView).toList());
        return general.response("ok", "Admin notifications fetched", data);
    }

    @Transactional
    public Map<String, Object> markAdminNotificationsAsRead(List<String> notificationIds) {
        int updated = (notificationIds == null || notificationIds.isEmpty())
                ? notificationRepository.markAllAdminAsRead(ReceiverType.Admin)
                : notificationRepository.markAdminAsRead(ReceiverType.Admin, notificationIds);
        return general.response("ok", "Admin notifications marked as read", Map.of("updatedCount", updated));
    }

    private Map<String, Object> toAdminNotificationView(Notification n) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("id", n.getId());
        data.put("receiverId", n.getReceiverId());
        data.put("receiverType", n.getReceiverType());
        data.put("title", n.getTitle());
        data.put("message", n.getMessage());
        data.put("type", n.getNotificationType());
        data.put("actionType", n.getActionType());
        data.put("read", n.isRead());
        data.put("actionUrl", n.getActionUrl());
        data.put("createdAt", n.getCreatedAt());
        data.put("updatedAt", n.getUpdatedAt());
        return data;
    }

    public User getUserById(String id) {
        if (id == null || id.isBlank())
            return null;
        return userRepository.findById(id).orElse(null);
    }

    public Remitter getRemitterById(String id) {
        if (id == null || id.isBlank())
            return null;
        return remitterRepository.findById(id).orElse(null);
    }

    @Caching(evict = {
            @CacheEvict(value = "AllUsersEmail", allEntries = true)
    })
    public Map<String, Object> addBulkUsers(List<Map<String, Object>> usersPayload) {
        if (usersPayload == null || usersPayload.isEmpty()) {
            Map<String, Object> emptyRes = new LinkedHashMap<>();
            emptyRes.put("total", 0);
            emptyRes.put("successCount", 0);
            emptyRes.put("failureCount", 0);
            emptyRes.put("errors", List.of(Map.of("row", 0, "reason", "No user records provided")));
            emptyRes.put("createdUsers", List.of());
            return emptyRes;
        }

        int successCount = 0;
        int failureCount = 0;
        List<Map<String, Object>> errors = new ArrayList<>();
        List<Map<String, Object>> createdUsers = new ArrayList<>();
        int size = usersPayload.size();

        for (int i = 0; i < size; i++) {
            int rowNum = i + 1;
            Map<String, Object> row = usersPayload.get(i);
            try {
                UserRegister user = general.toUserRegister(row);

                String name = general.stringValue(user.name());
                String email = general.stringValue(user.email());
                String phone = general.stringValue(user.phone());
                String password = general.stringValue(user.passwordHash());

                if (name == null || name.isBlank()) {
                    failureCount++;
                    errors.add(Map.of("row", rowNum, "email", email != null ? email : "N/A", "reason",
                            "Full name is required"));
                    continue;
                }
                if (email == null || !general.validateEmail(email)) {
                    failureCount++;
                    errors.add(Map.of("row", rowNum, "email", email != null ? email : "N/A", "reason",
                            "Valid email address is required"));
                    continue;
                }
                if (phone == null || !phone.matches("^\\d{10}$")) {
                    failureCount++;
                    errors.add(
                            Map.of("row", rowNum, "email", email, "reason", "Phone number must be exactly 10 digits"));
                    continue;
                }
                if (password == null || !general.validatePassword(password)) {
                    failureCount++;
                    errors.add(Map.of("row", rowNum, "email", email, "reason",
                            "Password must be 8-64 chars with uppercase, lowercase, digit, and special symbol"));
                    continue;
                }

                if (userRepository.existsByEmail(email)) {
                    failureCount++;
                    errors.add(Map.of("row", rowNum, "email", email, "reason",
                            "User with email '" + email + "' already exists"));
                    continue;
                }

                // if (userRepository.existsByPhone(phone)) {
                // failureCount++;
                // errors.add(Map.of("row", rowNum, "email", email, "reason",
                // "User with phone '" + phone + "' already exists"));
                // continue;
                // }

                String aadharNo = general.stringValue(user.aadharNo());
                if (aadharNo != null && !aadharNo.matches("^\\d{12}$")) {
                    failureCount++;
                    errors.add(
                            Map.of("row", rowNum, "email", email, "reason", "Aadhar number must be exactly 12 digits"));
                    continue;
                }

                LocalDate dob = null;
                if (user.dob() != null) {
                    try {
                        dob = general.parseDob(user.dob());
                    } catch (Exception e) {
                        failureCount++;
                        errors.add(Map.of("row", rowNum, "email", email, "reason",
                                "Invalid DOB: " + user.dob() + " (supported: YYYY-MM-DD or DD-MM-YYYY)"));
                        continue;
                    }
                }

                String bankName = general.stringValue(user.bankName());
                String accountHolderName = general.stringValue(user.accountHolderName());
                String accountNumber = general.stringValue(user.accountNumber());
                String ifscCode = general.stringValue(user.ifscCode());

                boolean hasBank = bankName != null || accountHolderName != null || accountNumber != null
                        || ifscCode != null;
                if (hasBank) {
                    if (bankName == null || bankName.isBlank()) {
                        failureCount++;
                        errors.add(Map.of("row", rowNum, "email", email, "reason",
                                "Bank name is required when bank details are provided"));
                        continue;
                    }
                    if (accountHolderName == null || !accountHolderName.matches("^[A-Za-z][A-Za-z\\s.'-]{1,49}$")) {
                        failureCount++;
                        errors.add(Map.of("row", rowNum, "email", email, "reason",
                                "Account holder name must be 2-50 characters with letters and valid characters"));
                        continue;
                    }
                    if (accountNumber == null || !accountNumber.matches("^\\d{9,18}$")) {
                        failureCount++;
                        errors.add(Map.of("row", rowNum, "email", email, "reason",
                                "Account number must be 9 to 18 digits"));
                        continue;
                    }
                    if (ifscCode == null || !ifscCode.toUpperCase().matches("^[A-Z]{4}0[A-Z0-9]{6}$")) {
                        failureCount++;
                        errors.add(Map.of("row", rowNum, "email", email, "reason",
                                "IFSC code must be 11 characters (e.g. SBIN0001234). Provided: " + ifscCode));
                        continue;
                    }
                }

                User newUser = new User();
                newUser.setId(general.generateUserId());
                newUser.setName(name);
                newUser.setEmail(email);
                newUser.setPhone(phone);
                newUser.setPasswordHash(apiService.makePasswordHash(password));
                newUser.setDob(dob);
                newUser.setMaritalStatus(
                        general.stringValue(user.maritalStatus()) != null ? general.stringValue(user.maritalStatus())
                                : "Single");
                newUser.setAadharNo(aadharNo);
                newUser.setEmailVerified(true);
                newUser.setPhoneVerified(true);
                newUser.setActive(true);

                if (user.guardian() != null) {
                    String gName = general.stringValue(user.guardian().get("name"));
                    String gRel = general.stringValue(user.guardian().get("relation"));
                    if (gName != null || gRel != null) {
                        Guardian guardian = new Guardian();
                        guardian.setName(gName != null ? gName : "");
                        guardian.setRelation(gRel != null ? gRel : "");
                        guardian.setUser(newUser);
                        newUser.setGuardian(guardian);
                    }
                }

                newUser.setAddress(general.stringValue(user.fullAddress()));

                if (user.nominee() != null) {
                    String nName = general.stringValue(user.nominee().get("name"));
                    String nAadhar = general.stringValue(user.nominee().get("aadharNo"));
                    String nPhone = general.stringValue(user.nominee().get("mobileNo"));
                    String nRel = general.stringValue(user.nominee().get("relation"));
                    if (nName != null || nAadhar != null || nPhone != null || nRel != null) {
                        Nominee nominee = new Nominee();
                        nominee.setName(nName != null ? nName : "");
                        nominee.setAadharNo(nAadhar != null ? nAadhar : "");
                        nominee.setMobileNo(nPhone != null ? nPhone : "");
                        nominee.setRelation(nRel != null ? nRel : "");
                        nominee.setUser(newUser);
                        List<Nominee> nominees = new ArrayList<>();
                        nominees.add(nominee);
                        newUser.setNominees(nominees);
                    }
                }

                if (hasBank) {
                    BankDetails bankDetails = new BankDetails();
                    bankDetails.setBankName(bankName);
                    bankDetails.setAccountHolderName(accountHolderName);
                    bankDetails.setAccountNumber(accountNumber);
                    bankDetails.setIfscCode(ifscCode.toUpperCase());
                    bankDetails.setUser(newUser);
                    newUser.setBankDetails(bankDetails);
                }

                userRepository.save(newUser);
                successCount++;
                createdUsers.add(Map.of("id", newUser.getId(), "name", newUser.getName(), "email", newUser.getEmail()));

                try {
                    activityLogService.log(
                            general.adminId(), general.adminName(), "ADMIN",
                            ActivityType.ACCOUNT_CREATED,
                            "Admin bulk created user " + newUser.getName(),
                            "USER", newUser.getId(),
                            Map.of("email", newUser.getEmail(), "bulk", true));
                } catch (Exception logEx) {
                    log.warn("Could not log activity for bulk user {}: {}", newUser.getId(), logEx.getMessage());
                }

            } catch (Exception e) {
                log.error("Failed to add user at row {}: {}", rowNum, e.getMessage(), e);
                failureCount++;
                errors.add(Map.of("row", rowNum, "email", String.valueOf(row.get("email")), "reason",
                        e.getMessage() != null ? e.getMessage() : "Error saving user"));
            }
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("total", usersPayload.size());
        result.put("successCount", successCount);
        result.put("failureCount", failureCount);
        result.put("errors", errors);
        result.put("createdUsers", createdUsers);
        return result;
    }

    public Map<String, Object> addBulkUsersFromCsv(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            return Map.of("total", 0, "successCount", 0, "failureCount", 0, "errors",
                    List.of(Map.of("row", 0, "reason", "CSV file is empty or missing")), "createdUsers", List.of());
        }
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8))) {
            List<Map<String, Object>> rows = parseCsv(reader);
            return addBulkUsers(rows);
        } catch (Exception e) {
            log.error("Failed to parse CSV file: {}", e.getMessage(), e);
            return Map.of("total", 0, "successCount", 0, "failureCount", 0, "errors",
                    List.of(Map.of("row", 0, "reason", "Failed to read CSV: " + e.getMessage())), "createdUsers",
                    List.of());
        }
    }

    public List<Map<String, Object>> parseCsv(BufferedReader reader) throws Exception {
        List<Map<String, Object>> list = new ArrayList<>();
        String headerLine = reader.readLine();
        if (headerLine == null) {
            return list;
        }
        if (headerLine.startsWith("\uFEFF")) {
            headerLine = headerLine.substring(1);
        }
        List<String> headers = parseCsvLine(headerLine);
        String line;
        while ((line = reader.readLine()) != null) {
            if (line.trim().isEmpty()) {
                continue;
            }
            List<String> cols = parseCsvLine(line);
            Map<String, Object> map = new LinkedHashMap<>();
            for (int i = 0; i < headers.size(); i++) {
                String header = headers.get(i).trim();
                String val = i < cols.size() ? cols.get(i).trim() : "";
                map.put(header, val);
            }
            list.add(map);
        }
        return list;
    }

    private List<String> parseCsvLine(String line) {
        List<String> values = new ArrayList<>();
        StringBuilder sb = new StringBuilder();
        boolean inQuotes = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c == '"') {
                if (inQuotes && i + 1 < line.length() && line.charAt(i + 1) == '"') {
                    sb.append('"');
                    i++;
                } else {
                    inQuotes = !inQuotes;
                }
            } else if (c == ',' && !inQuotes) {
                values.add(sb.toString().trim());
                sb.setLength(0);
            } else {
                sb.append(c);
            }
        }
        values.add(sb.toString().trim());
        return values;
    }

}
