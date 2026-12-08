package ch.toto.interviewprep.tx;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuditService {

    private final ClaimRepository repository;

    public AuditService(ClaimRepository repository) { this.repository = repository; }

    /** Own transaction: commits even if the caller rolls back. */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void audit(String reference) {
        repository.save(new ClaimEntity("AUDIT-" + reference));
    }

    /** Default REQUIRED: joins the caller's transaction. */
    @Transactional
    public void failingCheck() {
        throw new IllegalStateException("check failed");
    }
}
