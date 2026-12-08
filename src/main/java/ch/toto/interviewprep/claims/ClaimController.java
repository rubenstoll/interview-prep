package ch.toto.interviewprep.claims;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.net.URI;

@RestController
@RequestMapping("/claims")
public class ClaimController {

    public record NewClaim(@NotBlank String policyNumber, @NotNull @Positive BigDecimal amount) {}

    private final ClaimIntakeService service;

    public ClaimController(ClaimIntakeService service) { this.service = service; }

    @PostMapping
    public ResponseEntity<Claim> create(@RequestHeader("Idempotency-Key") String key,
                                        @Valid @RequestBody NewClaim body) {
        Claim claim = service.submit(key, body.policyNumber(), body.amount());
        return ResponseEntity.created(URI.create("/claims/" + claim.id())).body(claim);
    }

    @GetMapping("/{id}")
    public Claim get(@PathVariable("id") String id) {
        return service.find(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    // TRY: what should happen if the same key arrives with a different body? Implement it (409 or 422).
}
