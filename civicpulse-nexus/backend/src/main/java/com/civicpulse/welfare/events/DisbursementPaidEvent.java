package com.civicpulse.welfare.events;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record DisbursementPaidEvent(
    Long disbursementId,
    String reference,
    Long schemeId,
    String schemeCode,
    String department,
    String fiscalYear,
    Long beneficiaryId,
    String citizenId,
    BigDecimal amount,
    LocalDateTime paidAt
) {}
