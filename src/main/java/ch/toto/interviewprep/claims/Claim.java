package ch.toto.interviewprep.claims;

import java.math.BigDecimal;

public record Claim(String id, String policyNumber, BigDecimal amount, Status status) {
    public enum Status { AUTO_APPROVED, MANUAL_REVIEW }
}
