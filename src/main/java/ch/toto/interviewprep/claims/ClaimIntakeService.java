package ch.toto.interviewprep.claims;

import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class ClaimIntakeService {

    static final BigDecimal LIMIT = new BigDecimal("1000");

    private final PartnerClient partner;
    // In memory for practice only. In production: database with a unique constraint.
    private final Map<String, Claim> byKey = new ConcurrentHashMap<>();
    private final Map<String, Claim> byId = new ConcurrentHashMap<>();

    public ClaimIntakeService(PartnerClient partner) { this.partner = partner; }

    public Claim submit(String idempotencyKey, String policyNumber, BigDecimal amount) {
        return byKey.computeIfAbsent(idempotencyKey, key -> {
            var claim = new Claim(UUID.randomUUID().toString(), policyNumber, amount,
                    decide(policyNumber, amount));
            byId.put(claim.id(), claim);
            return claim;
        });
    }

    private Claim.Status decide(String policyNumber, BigDecimal amount) {
        if (amount.compareTo(LIMIT) > 0) return Claim.Status.MANUAL_REVIEW;
        try {
            return partner.isSuspicious(policyNumber)
                    ? Claim.Status.MANUAL_REVIEW : Claim.Status.AUTO_APPROVED;
        } catch (RuntimeException e) {
            return Claim.Status.MANUAL_REVIEW; // partner down: fail safe
        }
    }

    public Optional<Claim> find(String id) { return Optional.ofNullable(byId.get(id)); }
}
