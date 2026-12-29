package com.civicpulse.reporting.controller;

import com.civicpulse.reporting.dto.ReportDtos.DepartmentResponse;
import com.civicpulse.reporting.dto.ReportDtos.FeedbackRequest;
import com.civicpulse.reporting.dto.ReportDtos.FeedbackResponse;
import com.civicpulse.reporting.dto.ReportDtos.SummaryResponse;
import com.civicpulse.reporting.dto.ReportDtos.TrendResponse;
import com.civicpulse.reporting.service.ReportingService;
import jakarta.validation.Valid;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/reports")
public class ReportsController {
    private final ReportingService reporting;

    public ReportsController(ReportingService reporting) {
        this.reporting = reporting;
    }

    @GetMapping("/summary")
    public SummaryResponse summary() {
        return reporting.summary();
    }

    @GetMapping("/departments")
    public List<DepartmentResponse> departments() {
        return reporting.departments();
    }

    @GetMapping("/trend")
    public List<TrendResponse> trend(@RequestParam(defaultValue = "7") int days) {
        if (days < 1 || days > 365) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "days must be between 1 and 365.");
        }
        return reporting.trend(days);
    }

    @GetMapping("/today")
    public SummaryResponse today() {
        return reporting.today();
    }

    @PostMapping("/feedback")
    public ResponseEntity<FeedbackResponse> feedback(@Valid @RequestBody FeedbackRequest request) {
        return ResponseEntity.status(201).body(reporting.submitFeedback(request));
    }

    @GetMapping("/export")
    public ResponseEntity<byte[]> export() {
        byte[] content = reporting.departmentCsv().getBytes(StandardCharsets.UTF_8);
        return ResponseEntity.ok()
            .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
            .header(HttpHeaders.CONTENT_DISPOSITION,
                ContentDisposition.attachment().filename("department-report.csv").build().toString())
            .body(content);
    }
}
