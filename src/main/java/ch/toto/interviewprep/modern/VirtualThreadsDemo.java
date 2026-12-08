package ch.toto.interviewprep.modern;

import java.time.Duration;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.stream.IntStream;

/** 1000 blocking "partner calls" of 100 ms each, on platform and on virtual threads. */
public class VirtualThreadsDemo {

    static long run(ExecutorService executor) {
        long start = System.nanoTime();
        try (executor) { // close() waits for all submitted tasks
            IntStream.range(0, 1000).forEach(i -> executor.submit(() -> {
                Thread.sleep(Duration.ofMillis(100)); // stands in for blocking I/O
                return i;
            }));
        }
        return Duration.ofNanos(System.nanoTime() - start).toMillis();
    }

    public static void main(String[] args) {
        System.out.println("fixed pool of 50: " + run(Executors.newFixedThreadPool(50)) + " ms");
        System.out.println("virtual threads:  " + run(Executors.newVirtualThreadPerTaskExecutor()) + " ms");
    }

    /*
     * Say it in the interview:
     *  - good for many blocking I/O tasks, no gain for CPU-bound work
     *  - do not pool them; limit scarce resources (DB connections) with a Semaphore or pool
     *  - in Java 21, blocking inside synchronized pins the carrier thread (improved in Java 24)
     *  - Spring Boot: spring.threads.virtual.enabled=true
     */
}
