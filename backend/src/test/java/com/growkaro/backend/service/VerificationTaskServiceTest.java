package com.growkaro.backend.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.growkaro.backend.DTO.VerificationTaskView;
import com.growkaro.backend.common.General;
import com.growkaro.backend.common.UserSchemeTaskSyncEvent;
import com.growkaro.backend.entity.DailyDeposit;
import com.growkaro.backend.entity.Employee;
import com.growkaro.backend.entity.Notification;
import com.growkaro.backend.entity.Scheme;
import com.growkaro.backend.entity.UserScheme;
import com.growkaro.backend.entity.VerificationTask;
import com.growkaro.backend.entity.VerificationTaskRecord;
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
import com.growkaro.backend.common.NotificationBroadcaster;

class VerificationTaskServiceTest {

    @Test
    void pausedTaskViewShowsPausedUntilResumed() {
        VerificationTask task = task("paused-task",
                VerificationTaskCategory.USER_SCHEME_ENROLLMENT_CHECK,
                VerificationTaskScopeType.SCHEME, "scheme-1", null, null);
        task.setAssignee(assignee("employee-1"));

        assertEquals("COMPLETED", VerificationTaskView.from(task, 1, 1, 0, 0).status());

        task.setPaused(true);
        assertEquals("PAUSED", VerificationTaskView.from(task, 1, 1, 0, 0).status());
    }

    @Test
    void syncsNewEnrollmentAndInRangeDepositsIntoMatchingTasks() {
        VerificationTaskRepository taskRepository = mock(VerificationTaskRepository.class);
        VerificationTaskRecordRepository recordRepository = mock(VerificationTaskRecordRepository.class);
        UserSchemeRepository userSchemeRepository = mock(UserSchemeRepository.class);
        NotificationRepository notificationRepository = mock(NotificationRepository.class);
        NotificationBroadcaster notificationBroadcaster = mock(NotificationBroadcaster.class);
        VerificationTaskService service = new VerificationTaskService(
                taskRepository,
                recordRepository,
                mock(VerificationTaskAuditRepository.class),
                mock(EmployeeRepository.class),
                userSchemeRepository,
                mock(SchemeRepository.class),
                mock(UserRepository.class),
                notificationRepository,
                notificationBroadcaster,
                mock(EmployeeService.class),
                mock(LocalFileStorageService.class),
                mock(General.class));

        Scheme scheme = new Scheme();
        scheme.setSchemeId("scheme-1");
        scheme.setSchemeName("Scheme One");
        scheme.setSchemeCategory("GOLD");
        UserScheme userScheme = new UserScheme();
        userScheme.setUserSchemeId("enrollment-1");
        userScheme.setScheme(scheme);
        userScheme.setDailyDepositLedger(new ArrayList<>(List.of(
                new DailyDeposit("deposit-in-range", LocalDate.of(2026, 12, 10),
                        new BigDecimal("100"), "UPI", null, null, true),
                new DailyDeposit("second-deposit-in-range", LocalDate.of(2026, 12, 11),
                        new BigDecimal("150"), "UPI", null, null, true),
                new DailyDeposit("deposit-out-of-range", LocalDate.of(2026, 11, 30),
                        new BigDecimal("100"), "UPI", null, null, true),
                new DailyDeposit("deposit-rejected", LocalDate.of(2026, 12, 10),
                        new BigDecimal("100"), "UPI", null, null, false))));

        VerificationTask enrollmentTask = task("enrollment-task",
                VerificationTaskCategory.USER_SCHEME_ENROLLMENT_CHECK,
                VerificationTaskScopeType.SCHEME, "scheme-1", null, null);
        VerificationTask depositTask = task("deposit-task",
                VerificationTaskCategory.DAILY_DEPOSIT_PAYMENT_ENTRY_CHECK,
                VerificationTaskScopeType.CATEGORY, "GOLD",
                LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31));
        enrollmentTask.setAssignee(assignee("employee-1"));
        depositTask.setAssignee(assignee("employee-2"));
        when(userSchemeRepository.findTaskEnrollmentsByIds(List.of("enrollment-1")))
                .thenReturn(List.of(userScheme));
        when(taskRepository.findByCategory(eq(VerificationTaskCategory.USER_SCHEME_ENROLLMENT_CHECK)))
                .thenReturn(List.of(enrollmentTask));
        when(taskRepository.findByCategory(eq(VerificationTaskCategory.DAILY_DEPOSIT_PAYMENT_ENTRY_CHECK)))
                .thenReturn(List.of(depositTask));
        when(recordRepository.existsByTask_IdAndSourceTypeAndSourceRecordId(any(), any(), any()))
                .thenReturn(false);
        List<VerificationTaskRecord> savedRecords = new ArrayList<>();
        doAnswer(invocation -> {
            Iterable<VerificationTaskRecord> records = invocation.getArgument(0);
            records.forEach(savedRecords::add);
            return records;
        }).when(recordRepository).saveAll(any());

        service.syncNewUserSchemeRecords(new UserSchemeTaskSyncEvent("enrollment-1"));

        assertEquals(3, savedRecords.size());
        assertEquals(VerificationRecordType.ENROLLMENT, savedRecords.get(0).getSourceType());
        assertEquals("enrollment-1", savedRecords.get(0).getSourceRecordId());
        assertEquals(VerificationRecordType.DEPOSIT, savedRecords.get(1).getSourceType());
        assertEquals("deposit-in-range", savedRecords.get(1).getSourceRecordId());
        assertEquals(VerificationRecordStatus.UNVERIFIED, savedRecords.get(1).getState());
        verify(recordRepository, org.mockito.Mockito.times(2)).saveAll(anyList());
        verify(notificationRepository).save(org.mockito.ArgumentMatchers.argThat(notification ->
                notification.getActionType() == Notification.ActionType.TASK_RECORDS_ADDED
                        && notification.getMessage().contains("1 new record was added")));
        verify(notificationRepository).save(org.mockito.ArgumentMatchers.argThat(notification ->
                notification.getActionType() == Notification.ActionType.TASK_RECORDS_ADDED
                        && notification.getMessage().contains("2 new records were added")));
    }

    @Test
    void syncsNewRecordsIntoCompletedTasksAndNotifiesAssigneeOfTheAddedCount() {
        VerificationTaskRepository taskRepository = mock(VerificationTaskRepository.class);
        VerificationTaskRecordRepository recordRepository = mock(VerificationTaskRecordRepository.class);
        UserSchemeRepository userSchemeRepository = mock(UserSchemeRepository.class);
        NotificationRepository notificationRepository = mock(NotificationRepository.class);
        NotificationBroadcaster notificationBroadcaster = mock(NotificationBroadcaster.class);
        VerificationTaskService service = new VerificationTaskService(
                taskRepository,
                recordRepository,
                mock(VerificationTaskAuditRepository.class),
                mock(EmployeeRepository.class),
                userSchemeRepository,
                mock(SchemeRepository.class),
                mock(UserRepository.class),
                notificationRepository,
                notificationBroadcaster,
                mock(EmployeeService.class),
                mock(LocalFileStorageService.class),
                mock(General.class));
        Scheme scheme = new Scheme();
        scheme.setSchemeId("scheme-1");
        scheme.setSchemeCategory("GOLD");
        UserScheme userScheme = new UserScheme();
        userScheme.setUserSchemeId("enrollment-1");
        userScheme.setScheme(scheme);
        VerificationTask task = task("completed-task",
                VerificationTaskCategory.USER_SCHEME_ENROLLMENT_CHECK,
                VerificationTaskScopeType.SCHEME, "scheme-1", null, null);
        Employee assignee = mock(Employee.class);
        when(assignee.getId()).thenReturn("employee-1");
        task.setAssignee(assignee);
        when(userSchemeRepository.findTaskEnrollmentsByIds(List.of("enrollment-1")))
                .thenReturn(List.of(userScheme));
        when(taskRepository.findByCategory(eq(VerificationTaskCategory.USER_SCHEME_ENROLLMENT_CHECK)))
                .thenReturn(List.of(task));
        when(taskRepository.findByCategory(eq(VerificationTaskCategory.DAILY_DEPOSIT_PAYMENT_ENTRY_CHECK)))
                .thenReturn(List.of());
        when(recordRepository.existsByTask_IdAndSourceTypeAndSourceRecordId(any(), any(), any()))
                .thenReturn(false);

        service.syncNewUserSchemeRecords(new UserSchemeTaskSyncEvent("enrollment-1"));

        verify(recordRepository).saveAll(anyList());
        verify(notificationRepository).save(org.mockito.ArgumentMatchers.argThat(notification ->
                notification.getActionType() == Notification.ActionType.TASK_RECORDS_ADDED
                        && notification.getMessage().contains("1 new record was added")));
        verify(notificationBroadcaster).sendToReceiver(
                eq(Notification.ReceiverType.Employee), eq("employee-1"), any(Notification.class));
    }

    private VerificationTask task(
            String id,
            VerificationTaskCategory category,
            VerificationTaskScopeType scopeType,
            String scopeValue,
            LocalDate fromDate,
            LocalDate toDate) {
        VerificationTask task = new VerificationTask();
        task.setId(id);
        task.setCategory(category);
        task.setScopeType(scopeType);
        task.setScopeValue(scopeValue);
        task.setScopeLabel(scopeValue);
        task.setDepositFromDate(fromDate);
        task.setDepositToDate(toDate);
        return task;
    }

    private Employee assignee(String id) {
        Employee employee = mock(Employee.class);
        when(employee.getId()).thenReturn(id);
        return employee;
    }
}
