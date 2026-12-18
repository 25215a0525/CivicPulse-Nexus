package com.civicpulse.welfare.service;

import java.util.List;

public class WelfareComplianceException extends RuntimeException {
    private final List<String> violations;

    public WelfareComplianceException(List<String> violations) {
        super(String.join(" ", violations));
        this.violations = List.copyOf(violations);
    }

    public List<String> getViolations() { return violations; }
}
