package com.civicpulse.reporting.service;

import com.civicpulse.reporting.dto.ReportDtos.DepartmentResponse;
import com.civicpulse.reporting.dto.ReportDtos.FeedbackRequest;
import com.civicpulse.reporting.dto.ReportDtos.FeedbackResponse;
import com.civicpulse.reporting.dto.ReportDtos.SummaryResponse;
import com.civicpulse.reporting.dto.ReportDtos.TrendResponse;
import com.civicpulse.reporting.entity.Feedback;
import com.civicpulse.reporting.entity.ReportingEvent;
import com.civicpulse.reporting.repository.FeedbackRepository;
import com.civicpulse.reporting.repository.ReportingEventRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReportingService {
    private static final String FILED = "grievance-filed";
    private static final String RESOLVED = "grievance-resolved";
    private static final String CERTIFICATE = "certificate-issued";
    private static final String WELFARE = "welfare-disbursed";

    private final ReportingEventRepository events;
    private final FeedbackRepository feedback;

    public ReportingService(ReportingEventRepository events, FeedbackRepository feedback) {
        this.events = events;
        this.feedback = feedback;
    }

    @Transactional(readOnly = true)
    public SummaryResponse summary() {
        return summarize(events.findAllByOrderByOccurredAtAsc(), feedback.findAll());
    }

    @Transactional(readOnly = true)
    public List<DepartmentResponse> departments() {
        Map<String, List<ReportingEvent>> byDepartment = events.findAllByOrderByOccurredAtAsc().stream()
            .filter(event -> FILED.equals(event.getEventType()) || RESOLVED.equals(event.getEventType()))
            .collect(Collectors.groupingBy(event -> event.getDepartment() == null ? "Unassigned" : event.getDepartment(),
                TreeMap::new, Collectors.toList()));
        return byDepartment.entrySet().stream().map(entry -> {
            List<ReportingEvent> records = entry.getValue();
            List<ReportingEvent> resolved = records.stream().filter(event -> RESOLVED.equals(event.getEventType())).toList();
            long withinSla = resolved.stream().filter(event -> Boolean.TRUE.equals(event.getWithinSla())).count();
            long hours = resolved.stream().map(ReportingEvent::getResolutionHours).filter(value -> value != null)
                .mapToLong(Long::longValue).sum();
            return new DepartmentResponse(entry.getKey(),
                records.stream().filter(event -> FILED.equals(event.getEventType())).count(),
                resolved.size(), percent(withinSla, resolved.size()), average(hours, resolved.size()));
        }).toList();
    }

    @Transactional(readOnly = true)
    public List<TrendResponse> trend(int days) {
        LocalDate today = LocalDate.now();
        LocalDate start = today.minusDays(days - 1L);
        Map<LocalDate, List<ReportingEvent>> byDay = events.findAllByOrderByOccurredAtAsc().stream()
            .filter(event -> !event.getOccurredAt().toLocalDate().isBefore(start)
                && !event.getOccurredAt().toLocalDate().isAfter(today))
            .collect(Collectors.groupingBy(event -> event.getOccurredAt().toLocalDate()));
        List<TrendResponse> result = new ArrayList<>(days);
        for (LocalDate day = start; !day.isAfter(today); day = day.plusDays(1)) {
            List<ReportingEvent> records = byDay.getOrDefault(day, List.of());
            result.add(new TrendResponse(day,
                records.stream().filter(event -> FILED.equals(event.getEventType())).count(),
                records.stream().filter(event -> RESOLVED.equals(event.getEventType())).count()));
        }
        return result;
    }

    @Transactional(readOnly = true)
    public SummaryResponse today() {
        LocalDate today = LocalDate.now();
        List<ReportingEvent> todaysEvents = events.findAllByOrderByOccurredAtAsc().stream()
            .filter(event -> event.getOccurredAt().toLocalDate().equals(today)).toList();
        List<Feedback> todaysFeedback = feedback.findAll().stream()
            .filter(item -> item.getCreatedAt().toLocalDate().equals(today)).toList();
        return summarize(todaysEvents, todaysFeedback);
    }

    @Transactional
    public FeedbackResponse submitFeedback(FeedbackRequest request) {
        Feedback saved = feedback.saveAndFlush(new Feedback(request.citizenId(), request.rating(), request.remarks()));
        return new FeedbackResponse(saved.getFeedbackId().toString(), saved.getCitizenId(),
            saved.getRating(), saved.getRemarks(), saved.getCreatedAt());
    }

    @Transactional(readOnly = true)
    public String departmentCsv() {
        StringBuilder csv = new StringBuilder("department,filed,resolved,serviceSlaPercent,mttrHours\r\n");
        for (DepartmentResponse department : departments()) {
            csv.append(csvValue(department.department())).append(',')
                .append(department.filed()).append(',')
                .append(department.resolved()).append(',')
                .append(department.serviceSla().toPlainString()).append(',')
                .append(department.mttrHours().toPlainString()).append("\r\n");
        }
        return csv.toString();
    }

    private SummaryResponse summarize(List<ReportingEvent> records, List<Feedback> feedbackRecords) {
        List<ReportingEvent> resolved = matching(records, RESOLVED);
        long filedCount = matching(records, FILED).size();
        long withinSla = resolved.stream().filter(event -> Boolean.TRUE.equals(event.getWithinSla())).count();
        long resolutionHours = resolved.stream().map(ReportingEvent::getResolutionHours).filter(value -> value != null)
            .mapToLong(Long::longValue).sum();
        BigDecimal satisfaction = feedbackRecords.stream().map(item -> BigDecimal.valueOf(item.getRating()))
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        satisfaction = feedbackRecords.isEmpty() ? BigDecimal.ZERO
            : satisfaction.divide(BigDecimal.valueOf(feedbackRecords.size()), 2, RoundingMode.HALF_UP);

        return new SummaryResponse(
            satisfaction,
            percent(withinSla, resolved.size()),
            sum(records, CERTIFICATE),
            sum(records, WELFARE),
            percent(resolved.size(), filedCount),
            average(resolutionHours, resolved.size()));
    }

    private List<ReportingEvent> matching(List<ReportingEvent> records, String eventType) {
        return records.stream().filter(event -> eventType.equals(event.getEventType())).toList();
    }

    private BigDecimal sum(List<ReportingEvent> records, String eventType) {
        return records.stream().filter(event -> eventType.equals(event.getEventType()))
            .map(ReportingEvent::getAmount).filter(value -> value != null)
            .reduce(BigDecimal.ZERO, BigDecimal::add).setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal percent(long numerator, long denominator) {
        return denominator == 0 ? BigDecimal.ZERO.setScale(2)
            : BigDecimal.valueOf(numerator).multiply(BigDecimal.valueOf(100))
                .divide(BigDecimal.valueOf(denominator), 2, RoundingMode.HALF_UP);
    }

    private BigDecimal average(long total, long count) {
        return count == 0 ? BigDecimal.ZERO.setScale(2)
            : BigDecimal.valueOf(total).divide(BigDecimal.valueOf(count), 2, RoundingMode.HALF_UP);
    }

    private String csvValue(String value) {
        String escaped = value.replace("\"", "\"\"");
        return "\"" + escaped + "\"";
    }
}
