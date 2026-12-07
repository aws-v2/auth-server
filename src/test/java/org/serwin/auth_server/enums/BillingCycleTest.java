package org.serwin.auth_server.enums;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class BillingCycleTest {

    @Test
    void monthlyScheduleKeepsSignupDayAcrossShortMonths() {
        LocalDateTime signup = LocalDateTime.of(2026, 1, 31, 10, 30);
        LocalDateTime firstDue = LocalDateTime.of(2026, 2, 28, 10, 30);

        assertThat(BillingCycle.MONTHLY.nextAfter(firstDue, signup))
                .isEqualTo(LocalDateTime.of(2026, 3, 31, 10, 30));
    }

    @Test
    void weeklyScheduleAdvancesBySevenDays() {
        LocalDateTime due = LocalDateTime.of(2026, 6, 1, 10, 30);

        assertThat(BillingCycle.WEEKLY.nextAfter(due, due.minusWeeks(1)))
                .isEqualTo(LocalDateTime.of(2026, 6, 8, 10, 30));
    }
}
