package org.serwin.auth_server.enums;

import com.fasterxml.jackson.annotation.JsonCreator;

import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.Locale;

public enum BillingCycle {
    WEEKLY,
    MONTHLY;

    @JsonCreator
    public static BillingCycle fromValue(String value) {
        return value == null ? null : valueOf(value.trim().toUpperCase(Locale.ROOT));
    }

    public LocalDateTime nextAfter(LocalDateTime dateTime) {
        return this == WEEKLY ? dateTime.plusWeeks(1) : dateTime.plusMonths(1);
    }

    public LocalDateTime nextAfter(LocalDateTime dateTime, LocalDateTime anchor) {
        if (this == WEEKLY) {
            return dateTime.plusWeeks(1);
        }

        long monthsSinceAnchor = (dateTime.getYear() - anchor.getYear()) * 12L
                + dateTime.getMonthValue() - anchor.getMonthValue();
        YearMonth nextMonth = YearMonth.from(anchor).plusMonths(monthsSinceAnchor + 1);
        int dayOfMonth = Math.min(anchor.getDayOfMonth(), nextMonth.lengthOfMonth());
        return LocalDateTime.of(nextMonth.atDay(dayOfMonth), anchor.toLocalTime());
    }
}
