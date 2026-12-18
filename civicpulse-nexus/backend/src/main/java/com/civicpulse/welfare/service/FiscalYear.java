package com.civicpulse.welfare.service;

import java.time.LocalDate;

public final class FiscalYear {
    private FiscalYear() {}

    public static String forDate(LocalDate date) {
        int startingYear = date.getMonthValue() >= 4 ? date.getYear() : date.getYear() - 1;
        return "%d-%02d".formatted(startingYear, (startingYear + 1) % 100);
    }

    public static boolean isValid(String value) {
        if (value == null || !value.matches("\\d{4}-\\d{2}")) return false;
        int year = Integer.parseInt(value.substring(0, 4));
        return value.endsWith("%02d".formatted((year + 1) % 100));
    }
}
