package ch.toto.interviewprep.basics;

import java.util.HashSet;
import java.util.Objects;

public class EqualsHashCodeDemo {

    /** BUG: equals without hashCode. */
    static final class BrokenKey {
        final String id;
        BrokenKey(String id) { this.id = id; }
        @Override public boolean equals(Object o) {
            return o instanceof BrokenKey k && k.id.equals(id);
        }
    }

    /** BUG waiting to happen: hashCode depends on a field that can change. */
    static final class MutableKey {
        String id;
        MutableKey(String id) { this.id = id; }
        @Override public boolean equals(Object o) {
            return o instanceof MutableKey k && Objects.equals(k.id, id);
        }
        @Override public int hashCode() { return Objects.hash(id); }
    }

    record GoodKey(String id) {}

    public static void main(String[] args) {
        var broken = new HashSet<BrokenKey>();
        broken.add(new BrokenKey("C-1"));
        System.out.println("broken, equal key found? " + broken.contains(new BrokenKey("C-1")));

        var mutable = new HashSet<MutableKey>();
        var key = new MutableKey("C-1");
        mutable.add(key);
        key.id = "C-2";
        System.out.println("mutated, same object found? " + mutable.contains(key));
        System.out.println("but size is " + mutable.size());

        var good = new HashSet<GoodKey>();
        good.add(new GoodKey("C-1"));
        System.out.println("record found? " + good.contains(new GoodKey("C-1")));
    }

    // TRY: fix BrokenKey. Then explain why a JPA entity with a generated id needs care here.
}
