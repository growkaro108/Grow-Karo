package com.growkaro.backend.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.growkaro.backend.common.General;
import com.growkaro.backend.repository.MonthlyInvestmentTotal;
import com.growkaro.backend.repository.RemitterRepository;
import com.growkaro.backend.repository.SchemeRepository;
import com.growkaro.backend.repository.SupportIssueRepository;
import com.growkaro.backend.repository.UserRepository;
import com.growkaro.backend.repository.UserSchemeRepository;

class ApiServiceTest {

    @Test
    void homeGraphAggregatesOnlyNonzeroMonthsFromTheLatestTwelveCalendarMonths() {
        UserSchemeRepository userSchemeRepository = mock(UserSchemeRepository.class);
        General general = mock(General.class);
        LocalDate currentDate = LocalDate.of(2026, 3, 18);
        when(general.getCurrentDate()).thenReturn(currentDate);
        when(userSchemeRepository.findMonthlyInvestmentData(
                LocalDateTime.of(2025, 4, 1, 0, 0),
                LocalDateTime.of(2026, 4, 1, 0, 0)))
                .thenReturn(List.of(
                        new MonthlyInvestmentTotal(1, new BigDecimal("1250.00")),
                        new MonthlyInvestmentTotal(2, BigDecimal.ZERO),
                        new MonthlyInvestmentTotal(3, new BigDecimal("3750.00"))));
        when(general.response(eq("success"), eq("Home graph loaded"), any()))
                .thenAnswer(invocation -> Map.of(
                        "status", invocation.getArgument(0),
                        "data", invocation.getArgument(2)));

        ApiService service = new ApiService(
                mock(UserRepository.class),
                mock(RemitterRepository.class),
                mock(SupportIssueRepository.class),
                userSchemeRepository,
                mock(SchemeRepository.class),
                general);

        Map<String, Object> response = service.homeGraph();

        verify(userSchemeRepository).findMonthlyInvestmentData(
                LocalDateTime.of(2025, 4, 1, 0, 0),
                LocalDateTime.of(2026, 4, 1, 0, 0));
        Map<?, ?> graph = assertInstanceOf(Map.class, response.get("data"));
        assertEquals(List.of("jan", "mar"), new ArrayList<>(graph.keySet()));
        assertEquals(new BigDecimal("1250.00"), graph.get("jan"));
        assertEquals(new BigDecimal("3750.00"), graph.get("mar"));
    }

    @Test
    void homeGraphReportsRepositoryFailuresWithoutReturningAChart() {
        UserSchemeRepository userSchemeRepository = mock(UserSchemeRepository.class);
        General general = mock(General.class);
        when(general.getCurrentDate()).thenReturn(LocalDate.of(2026, 3, 18));
        when(userSchemeRepository.findMonthlyInvestmentData(any(), any()))
                .thenThrow(new IllegalStateException("database unavailable"));
        when(general.response(eq("error"), eq("Error in home graph"), eq(null)))
                .thenReturn(Map.of("status", "error", "data", Map.of()));

        ApiService service = new ApiService(
                mock(UserRepository.class),
                mock(RemitterRepository.class),
                mock(SupportIssueRepository.class),
                userSchemeRepository,
                mock(SchemeRepository.class),
                general);

        assertEquals("error", service.homeGraph().get("status"));
    }
}
