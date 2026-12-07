package com.example.review.tx;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.UnexpectedRollbackException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Cover the assertions, predict "saved or not?", then run.
 * The test class is deliberately NOT @Transactional, so commits really happen.
 */
@SpringBootTest
class TransactionalBehaviourTest {

    @Autowired ClaimService service;
    @Autowired ClaimRepository repository;

    @BeforeEach
    void clean() { repository.deleteAll(); }

    @Test
    void runtimeExceptionRollsBack() {
        assertThatThrownBy(() -> service.saveThenRuntimeException("A"))
                .isInstanceOf(IllegalStateException.class);
        assertThat(repository.existsByReference("A")).isFalse();
    }

    @Test
    void checkedExceptionStillCommits() {
        assertThatThrownBy(() -> service.saveThenCheckedException("B"))
                .isInstanceOf(ClaimRejectedException.class);
        assertThat(repository.existsByReference("B")).isTrue();
    }

    @Test
    void rollbackForChangesThat() {
        assertThatThrownBy(() -> service.saveThenCheckedWithRollbackFor("C"))
                .isInstanceOf(ClaimRejectedException.class);
        assertThat(repository.existsByReference("C")).isFalse();
    }

    @Test
    void selfInvocationSkipsTheProxy() {
        assertThatThrownBy(() -> service.selfInvocation("D"))
                .isInstanceOf(IllegalStateException.class);
        // save() committed in the repository's own transaction
        assertThat(repository.existsByReference("D")).isTrue();
    }

    @Test
    void requiresNewSurvivesOuterRollback() {
        assertThatThrownBy(() -> service.auditThenFail("E"))
                .isInstanceOf(IllegalStateException.class);
        assertThat(repository.existsByReference("E")).isFalse();
        assertThat(repository.existsByReference("AUDIT-E")).isTrue();
    }

    @Test
    void swallowedInnerFailureStillRollsBack() {
        assertThatThrownBy(() -> service.catchInnerFailure("F"))
                .isInstanceOf(UnexpectedRollbackException.class);
        assertThat(repository.existsByReference("F")).isFalse();
    }

    // TRY: fix selfInvocation (move the method to another bean, or use TransactionTemplate)
    // and change the assertion to isFalse().
}
