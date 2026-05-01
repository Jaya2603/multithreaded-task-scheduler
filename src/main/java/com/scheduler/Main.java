package com.scheduler;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.util.concurrent.atomic.AtomicInteger;

public class Main {
    private static final Logger log = LoggerFactory.getLogger(Main.class);

    public static void main(String[] args) throws InterruptedException {

        log.info("Starting Enterprise Multithreaded Task Scheduler...");

        TaskScheduler scheduler = new TaskScheduler(3, new RetryPolicy(200));

        scheduler.submit(new Task("PaymentJob", 10, 3, () -> {
            log.info("Processing credit card payment...");
        }));

        scheduler.submit(new Task("EmailJob", 5, 2, () -> {
            log.info("Sending welcome email to user...");
        }));

        AtomicInteger attempts = new AtomicInteger();
        scheduler.submit(new Task("FlakyJob", 1, 3, () -> {
            int attempt = attempts.incrementAndGet();
            log.info("Connecting to unstable API... (Try {})", attempt);
            if (attempt < 3) {
                throw new RuntimeException("API Connection Timeout");
            }
            log.info("Successfully connected to API!");
        }));

        scheduler.submit(new Task("BadJob", 1, 2, () -> {
            log.info("Attempting corrupt database read...");
            throw new RuntimeException("Database NullPointerException");
        }));

        // Allow tasks time to complete
        Thread.sleep(5000);
        scheduler.shutdown();
    }
}