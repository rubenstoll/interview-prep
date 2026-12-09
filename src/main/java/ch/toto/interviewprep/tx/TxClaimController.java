package ch.toto.interviewprep.tx;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import java.net.URI;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * The controller is NOT transactional. The transaction lives in ClaimService, so by the time an exception
 * reaches this class the rollback (or commit) has already happened and we only translate it to HTTP.
 */
@RestController
@RequestMapping("/tx/claims")
public class TxClaimController {

    public record NewClaimRequest(@NotBlank String reference) {}

    public record ClaimResponse(Long id, String reference) {}

    private final ClaimService service;

    public TxClaimController(ClaimService service) { this.service = service; }

    /** Happy path: JSON body is bound by @RequestBody, validated, then saved in one transaction. */
    @PostMapping
    public ResponseEntity<ClaimResponse> register(@Valid @RequestBody NewClaimRequest body) {
        ClaimEntity saved = service.register(body.reference());
        return ResponseEntity.created(URI.create("/tx/claims/" + saved.getId()))
                .body(new ClaimResponse(saved.getId(), saved.getReference()));
    }

    /** Unchecked exception: transaction rolled back, handled below as 500. */
    @PostMapping("/{ref}/runtime-failure")
    public void runtimeFailure(@PathVariable("ref") String ref) {
        service.saveThenRuntimeException(ref);
    }

    /** Checked exception with rollbackFor: transaction rolled back, handled below as 422. */
    @PostMapping("/{ref}/checked-failure")
    public void checkedFailure(@PathVariable("ref") String ref) throws ClaimRejectedException {
        service.saveThenCheckedWithRollbackFor(ref);
    }

    /** Audit row survives (REQUIRES_NEW), claim row is rolled back. */
    @PostMapping("/{ref}/audit-then-fail")
    public void auditThenFail(@PathVariable("ref") String ref) {
        service.auditThenFail(ref);
    }

    @ExceptionHandler(ClaimRejectedException.class)
    public ProblemDetail onRejected(ClaimRejectedException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.UNPROCESSABLE_ENTITY,
                e.getMessage() + " (changes rolled back)");
    }

    @ExceptionHandler(IllegalStateException.class)
    public ProblemDetail onFailure(IllegalStateException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.INTERNAL_SERVER_ERROR,
                "Claim processing failed, changes rolled back");
    }
}
