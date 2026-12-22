package com.fabrication.util;

import java.time.LocalDate;

/** Human-readable business numbers built from the database id, so they are always unique. */
public final class Numbers {
    private Numbers() {}

    public static String enquiryNo(Long id) { return "ENQ-" + LocalDate.now().getYear() + "-" + String.format("%05d", id); }
    public static String quotationNo(Long enquiryId) { return "QT-" + LocalDate.now().getYear() + "-" + String.format("%05d", enquiryId); }
    public static String projectNo(Long id) { return "PRJ-" + LocalDate.now().getYear() + "-" + String.format("%05d", id); }
}
