package com.fabrication.controller;

import com.fabrication.dto.AnalyticsDtos.DetailedAnalytics;
import com.fabrication.dto.AnalyticsDtos.SearchHit;
import com.fabrication.service.AnalyticsReportService;
import com.fabrication.service.AnalyticsService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

/** Admin-only detailed analytics, downloadable PDF/CSV reports, and global search. */
@RestController
@RequestMapping("/api/admin")
public class AdminAnalyticsController {
    private final AnalyticsService analytics;
    private final AnalyticsReportService reports;

    public AdminAnalyticsController(AnalyticsService analytics, AnalyticsReportService reports) {
        this.analytics = analytics; this.reports = reports;
    }

    @GetMapping("/analytics/detailed")
    public DetailedAnalytics detailed(
            @RequestParam(defaultValue = "YEAR") String range,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return analytics.detailed(range, from, to);
    }

    @GetMapping("/analytics/export/pdf")
    public ResponseEntity<byte[]> exportPdf(
            @RequestParam(defaultValue = "YEAR") String range,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        DetailedAnalytics data = analytics.detailed(range, from, to);
        byte[] pdf = reports.exportPdf(data);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"Chitrangan-Enterprises-Analytics-" + data.fromDate() + ".pdf\"")
                .body(pdf);
    }

    @GetMapping("/analytics/export/csv")
    public ResponseEntity<byte[]> exportCsv(
            @RequestParam(defaultValue = "YEAR") String range,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        DetailedAnalytics data = analytics.detailed(range, from, to);
        byte[] csv = reports.exportCsv(data);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("text/csv; charset=UTF-8"))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"Chitrangan-Enterprises-Analytics-" + data.fromDate() + ".csv\"")
                .body(csv);
    }

    @GetMapping("/search")
    public List<SearchHit> globalSearch(@RequestParam(defaultValue = "") String q) {
        return analytics.globalSearch(q);
    }
}
