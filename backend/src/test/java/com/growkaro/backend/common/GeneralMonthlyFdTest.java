package com.growkaro.backend.common;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.math.BigDecimal;
import java.util.ArrayList;

import org.junit.jupiter.api.Test;

import com.growkaro.backend.entity.Scheme;
import com.growkaro.backend.entity.UserScheme;

class GeneralMonthlyFdTest {
    private final General general = new General();

    @Test
    void calculatesMonthlyFdMaturityUsingTheBondsRateAndTerm() {
        Scheme scheme = new Scheme();
        scheme.setPlanType("FD");
        scheme.setPayoutFrequency("Monthly");
        scheme.setProfitPercentage(7.0);
        scheme.setTenure(720);

        UserScheme bond = new UserScheme();
        bond.setScheme(scheme);
        bond.setPaidAmount(new BigDecimal("50000.00"));
        bond.setContractTotalInterestPercentage(5.0);
        bond.setContractTenureDays(6);
        bond.setReedemLedger(new ArrayList<>());

        assertEquals(new BigDecimal("65000.00"), general.calculateMaturityAmount(bond));
    }
}
