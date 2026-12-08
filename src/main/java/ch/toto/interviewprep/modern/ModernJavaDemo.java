package ch.toto.interviewprep.modern;

import java.math.BigDecimal;
import java.util.List;

/** Records, sealed types, pattern matching. Run main() and predict the output first. */
public class ModernJavaDemo {

    /** Sealed: the compiler knows every subtype, so the switch below needs no default. */
    sealed interface Claim permits Motor, Household, Liability {}

    record Vehicle(String plate, int year) {}

    /** Record: final fields, generated constructor, accessors, equals, hashCode, toString. */
    record Motor(String id, BigDecimal amount, Vehicle vehicle) implements Claim {
        Motor { // compact constructor for validation
            if (amount.signum() < 0) throw new IllegalArgumentException("amount must be >= 0");
        }
    }

    record Household(String id, BigDecimal amount) implements Claim {}

    record Liability(String id, BigDecimal amount, boolean injury) implements Claim {}

    static String route(Claim claim) {
        return switch (claim) {
            // record pattern with nesting, plus a guard
            case Motor(var id, var amount, Vehicle(var plate, var year)) when year >= 2024 ->
                    id + ": new car " + plate + ", send to partner garage";
            case Motor m -> m.id() + ": standard motor assessment";
            case Household h when h.amount().compareTo(new BigDecimal("500")) < 0 ->
                    h.id() + ": auto-approve";
            case Household h -> h.id() + ": handler review";
            case Liability l when l.injury() -> l.id() + ": specialist team";
            case Liability l -> l.id() + ": handler review";
        };
    }

    public static void main(String[] args) {
        var claims = List.<Claim>of(
                new Motor("C-1", new BigDecimal("3200"), new Vehicle("ZH 1", 2025)),
                new Motor("C-2", new BigDecimal("900"), new Vehicle("ZH 2", 2015)),
                new Household("C-3", new BigDecimal("200")),
                new Liability("C-4", new BigDecimal("10000"), true));

        claims.forEach(c -> System.out.println(route(c)));

        var a = new Household("C-9", BigDecimal.TEN);
        var b = new Household("C-9", BigDecimal.TEN);
        System.out.println("records compare by value: " + a.equals(b));

        // Trap: record equality uses BigDecimal.equals, which looks at the scale
        System.out.println("10 equals 10.00? "
                + a.equals(new Household("C-9", new BigDecimal("10.00"))));

        Object o = a;
        if (o instanceof Household(var id, var amount) && amount.signum() > 0) {
            System.out.println("instanceof pattern: " + id);
        }
    }

    // TRY: add a record Travel to the permits list and compile. Why does route() now fail?
}
