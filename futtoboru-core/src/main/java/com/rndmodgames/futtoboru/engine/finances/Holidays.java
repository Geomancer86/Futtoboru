package com.rndmodgames.futtoboru.engine.finances;

import java.time.LocalDate;
import java.time.Month;

/**
 * GATE-02: the holidays that draw a bigger gate: Christmas Day, Boxing Day, New Year's Day, Good Friday and Easter
 * Monday. Holiday fixtures were the big days of the Victorian football year; which days a club played is not sourced
 * per club, so the list is a placeholder (D30). Pure date arithmetic, no state.
 */
public final class Holidays {

    private Holidays() {
    }

    /** True when {@code day} is one of the holidays. */
    public static boolean isHoliday(LocalDate day) {
        if (day == null) {
            return false;
        }
        if (day.getMonth() == Month.DECEMBER && (day.getDayOfMonth() == 25 || day.getDayOfMonth() == 26)) {
            return true;
        }
        if (day.getMonth() == Month.JANUARY && day.getDayOfMonth() == 1) {
            return true;
        }
        LocalDate easter = easter(day.getYear());
        return day.equals(easter.minusDays(2)) || day.equals(easter.plusDays(1));
    }

    /** Easter Sunday of {@code year} (Gregorian computus, the anonymous algorithm). */
    public static LocalDate easter(int year) {
        int a = year % 19;
        int b = year / 100;
        int c = year % 100;
        int d = b / 4;
        int e = b % 4;
        int f = (b + 8) / 25;
        int g = (b - f + 1) / 3;
        int h = (19 * a + b - d - g + 15) % 30;
        int i = c / 4;
        int k = c % 4;
        int l = (32 + 2 * e + 2 * i - h - k) % 7;
        int m = (a + 11 * h + 22 * l) / 451;
        int month = (h + l - 7 * m + 114) / 31;
        int dayOfMonth = (h + l - 7 * m + 114) % 31 + 1;
        return LocalDate.of(year, month, dayOfMonth);
    }
}
