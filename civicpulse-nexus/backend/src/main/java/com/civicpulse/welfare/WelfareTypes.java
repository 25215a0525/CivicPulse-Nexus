package com.civicpulse.welfare;

public final class WelfareTypes {
    private WelfareTypes() {}

    public enum SchemeStatus { DRAFT, ACTIVE, CLOSED }
    public enum BeneficiaryStatus { APPLIED, ELIGIBLE, ACTIVE, SUSPENDED, REJECTED }
    public enum DisbursementStatus { PENDING, PAID, FAILED }
    public enum ExpenseSourceType { DISBURSEMENT, MANUAL }
}
