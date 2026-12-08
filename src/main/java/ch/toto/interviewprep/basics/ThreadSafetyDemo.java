package ch.toto.interviewprep.basics;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.IntStream;

public class ThreadSafetyDemo {

    static int unsafe = 0;
    static int guarded = 0;
    static final Object LOCK = new Object();

    public static void main(String[] args) {
        var atomic = new AtomicInteger();
        var perStatus = new ConcurrentHashMap<String, Integer>();
        var processed = ConcurrentHashMap.<String>newKeySet();
        var accepted = new AtomicInteger();

        try (var pool = Executors.newFixedThreadPool(8)) {
            IntStream.range(0, 100_000).forEach(i -> pool.submit(() -> {
                unsafe++;                              // read, add, write: not atomic
                synchronized (LOCK) { guarded++; }
                atomic.incrementAndGet();
                perStatus.merge("OPEN", 1, Integer::sum); // atomic per key
                // idempotency: add() is one atomic check-and-insert
                if (processed.add("event-" + (i % 1000))) accepted.incrementAndGet();
            }));
        }

        System.out.println("unsafe   = " + unsafe + "   (often below 100000)");
        System.out.println("guarded  = " + guarded);
        System.out.println("atomic   = " + atomic.get());
        System.out.println("merge    = " + perStatus.get("OPEN"));
        System.out.println("accepted = " + accepted.get() + "   (duplicates ignored)");
    }

    // TRY: why is "if (!map.containsKey(k)) map.put(k, v)" unsafe even on a ConcurrentHashMap?
    // And why does an in-memory set not give idempotency across two pods?
}
