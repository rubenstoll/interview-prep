package ch.toto.interviewprep.basics;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.*;

class CollectionsStreamsDemoTest {

    private ArrayList<CollectionsStreamsDemo.Claim> claims;

    @BeforeEach
    void setUp() {
        claims = new ArrayList<>(List.of(
                new CollectionsStreamsDemo.Claim("C-1", "Anna", CollectionsStreamsDemo.Status.OPEN, new BigDecimal("100.50")),
                new CollectionsStreamsDemo.Claim("C-2", "Beat", CollectionsStreamsDemo.Status.PAID, new BigDecimal("900.00")),
                new CollectionsStreamsDemo.Claim("C-3", "Anna", CollectionsStreamsDemo.Status.OPEN, new BigDecimal("49.50"))));

    }

    @Test
    void totalByStatus() {
        Map<CollectionsStreamsDemo.Status, BigDecimal> result = CollectionsStreamsDemo.totalByStatus(claims);
        assertThat(result).isNotEmpty();
        // list has been reduced grouped by status and values added. Two statuses exist, add the claim amount
        assertThat(result).size().isEqualTo(3);

    }
}