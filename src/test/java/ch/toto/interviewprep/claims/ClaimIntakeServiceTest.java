package ch.toto.interviewprep.claims;

import ch.toto.interviewprep.claims.Claim;
import ch.toto.interviewprep.claims.ClaimIntakeService;
import ch.toto.interviewprep.claims.PartnerClient;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

/** Unit test: no Spring context, so it is fast. */
@ExtendWith(MockitoExtension.class)
class ClaimIntakeServiceTest {

    @Mock
    PartnerClient partner;
    @InjectMocks
    ClaimIntakeService service;

    @ParameterizedTest
    @CsvSource({
            "999.99,  false, AUTO_APPROVED",
            "1000.00, false, AUTO_APPROVED",
            "500.00,  true,  MANUAL_REVIEW"
    })
    void decidesStatus(BigDecimal amount, boolean suspicious, Claim.Status expected) {
        when(partner.isSuspicious("P-1")).thenReturn(suspicious);

        assertThat(service.submit("k", "P-1", amount).status()).isEqualTo(expected);
    }

    @Test
    void largeClaimDoesNotCallPartner() {
        var claim = service.submit("k", "P-1", new BigDecimal("1000.01"));

        assertThat(claim.status()).isEqualTo(Claim.Status.MANUAL_REVIEW);
        verifyNoInteractions(partner);
    }

    @Test
    void partnerOutageFallsBackToManualReview() {
        when(partner.isSuspicious(anyString())).thenThrow(new IllegalStateException("down"));

        assertThat(service.submit("k", "P-1", BigDecimal.TEN).status())
                .isEqualTo(Claim.Status.MANUAL_REVIEW);
    }

    @Test
    void sameKeyIsProcessedOnce() {
        var first = service.submit("k", "P-1", BigDecimal.TEN);
        var second = service.submit("k", "P-1", BigDecimal.TEN);

        assertThat(second).isEqualTo(first);
        verify(partner, times(1)).isSuspicious("P-1");
    }
}
