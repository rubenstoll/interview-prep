package ch.toto.interviewprep.basics;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;

public class CollectionsStreamsDemo {

    enum Status { OPEN, PAID, REJECTED }

    record Claim(String id, String customer, Status status, BigDecimal amount) {}

    static Map<Status, BigDecimal> totalByStatus(List<Claim> claims) {
        return claims.stream().collect(Collectors.groupingBy(
                Claim::status,
                () -> new EnumMap<>(Status.class),
                Collectors.reducing(BigDecimal.ZERO, Claim::amount, BigDecimal::add)));
    }

    public static void main(String[] args) {
        var claims = new ArrayList<>(List.of(
                new Claim("C-1", "Anna", Status.OPEN, new BigDecimal("100.50")),
                new Claim("C-2", "Beat", Status.PAID, new BigDecimal("900.00")),
                new Claim("C-3", "Anna", Status.OPEN, new BigDecimal("49.50"))));

        System.out.println("totals: " + totalByStatus(claims));

        System.out.println("top 2: " + claims.stream()
                .sorted(Comparator.comparing(Claim::amount).reversed())
                .limit(2).map(Claim::id).toList());

        // toMap throws on duplicate keys unless you give a merge function
        try {
            claims.stream().collect(Collectors.toMap(Claim::customer, Claim::amount));
        } catch (IllegalStateException e) {
            System.out.println("toMap without merge: " + e.getClass().getSimpleName());
        }
        System.out.println("per customer: " + claims.stream()
                .collect(Collectors.toMap(Claim::customer, Claim::amount, BigDecimal::add, TreeMap::new)));

        // Modifying a list while iterating over it
        try {
            for (Claim c : claims) {
                if (c.id().equals("C-1")) claims.remove(c);
            }
        } catch (ConcurrentModificationException e) {
            System.out.println("remove in for-each: ConcurrentModificationException");
        }
        claims.removeIf(c -> c.status() == Status.PAID); // the correct way
        System.out.println("after removeIf: " + claims.stream().map(Claim::id).toList());

        try {
            List.of(1, 2).add(3);
        } catch (UnsupportedOperationException e) {
            System.out.println("List.of is immutable");
        }
    }

    // TRY: write Map<String, List<String>> openIdsByCustomer(List<Claim>) without looking it up.
}
