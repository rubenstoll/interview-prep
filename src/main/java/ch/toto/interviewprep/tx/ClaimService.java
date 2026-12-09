package ch.toto.interviewprep.tx;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ClaimService {

    private final ClaimRepository repository;
    private final AuditService auditService;

    public ClaimService(ClaimRepository repository, AuditService auditService) {
        this.repository = repository;
        this.auditService = auditService;
    }

    /** Happy path: commits when the method returns normally. */
    @Transactional
    public ClaimEntity register(String ref) {
        return repository.save(new ClaimEntity(ref));
    }

    @Transactional
    public void saveThenRuntimeException(String ref) {
        repository.save(new ClaimEntity(ref));
        throw new IllegalStateException("boom");
    }

    @Transactional
    public void saveThenCheckedException(String ref) throws ClaimRejectedException {
        repository.save(new ClaimEntity(ref));
        throw new ClaimRejectedException("rejected");
    }

    @Transactional(rollbackFor = ClaimRejectedException.class)
    public void saveThenCheckedWithRollbackFor(String ref) throws ClaimRejectedException {
        repository.save(new ClaimEntity(ref));
        throw new ClaimRejectedException("rejected");
    }

    /** Calls this.xxx(), which bypasses the proxy, so the annotation is ignored. */
    public void selfInvocation(String ref) {
        saveThenRuntimeException(ref);
    }

    @Transactional
    public void auditThenFail(String ref) {
        repository.save(new ClaimEntity(ref));
        auditService.audit(ref);
        throw new IllegalStateException("boom");
    }

    /** Catching the exception does not help: the shared transaction is already rollback-only. */
    @Transactional
    public void catchInnerFailure(String ref) {
        repository.save(new ClaimEntity(ref));
        try {
            auditService.failingCheck();
        } catch (IllegalStateException ignored) {
            // looks handled, but is not
        }
    }
}
