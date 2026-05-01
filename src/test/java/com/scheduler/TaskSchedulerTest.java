package com.scheduler;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;
import static org.junit.jupiter.api.Assertions.*;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

class TaskSchedulerTest {

    private TaskScheduler scheduler;

    @BeforeEach
    void setUp() {
        scheduler = new TaskScheduler(3, new RetryPolicy(100));
    }

    @AfterEach
    void tearDown() {
        scheduler.shutdown();
    }

    @Test
    void testTaskCompletesSuccessfully() throws InterruptedException {
        CountDownLatch latch = new CountDownLatch(1);
        scheduler.submit(new Task("SuccessTask", 5, 3, () -> latch.countDown()));
        assertTrue(latch.await(5, TimeUnit.SECONDS));
    }

    // Test 2 FIXED: Added a blocker task to simulate a busy thread pool
    @Test
    void testPriorityOrdering() throws InterruptedException {
        AtomicInteger executionOrder = new AtomicInteger(0);
        AtomicInteger highPriorityOrder = new AtomicInteger(-1);
        AtomicInteger lowPriorityOrder  = new AtomicInteger(-1);
        CountDownLatch latch = new CountDownLatch(2);
        CountDownLatch blocker = new CountDownLatch(1);

        TaskScheduler singleThreadScheduler = new TaskScheduler(1, new RetryPolicy(100));

        // 1. Submit a blocker task to tie up the single worker thread
        singleThreadScheduler.submit(new Task("BlockerTask", 100, 0, () -> {
            try {
                blocker.await(5, TimeUnit.SECONDS); // Thread freezes here
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }));

        // 2. Now submit Low and High. Because the thread is frozen, these stay in the Queue!
        singleThreadScheduler.submit(new Task("LowTask", 1, 0, () -> {
            lowPriorityOrder.set(executionOrder.incrementAndGet());
            latch.countDown();
        }));

        singleThreadScheduler.submit(new Task("HighTask", 10, 0, () -> {
            highPriorityOrder.set(executionOrder.incrementAndGet());
            latch.countDown();
        }));

        // 3. Unfreeze the worker thread so it pulls tasks from the Queue (Highest first!)
        blocker.countDown();

        latch.await(5, TimeUnit.SECONDS);
        singleThreadScheduler.shutdown();

        assertTrue(highPriorityOrder.get() < lowPriorityOrder.get(),
                "High priority task should run BEFORE low priority task");
    }

    @Test
    void testTaskRetriesOnFailure() throws InterruptedException {
        AtomicInteger attemptCount = new AtomicInteger(0);
        CountDownLatch latch = new CountDownLatch(1);
        scheduler.submit(new Task("RetryTask", 5, 3, () -> {
            int attempt = attemptCount.incrementAndGet();
            if (attempt < 3) {
                throw new RuntimeException("Simulated failure");
            }
            latch.countDown();
        }));
        assertTrue(latch.await(10, TimeUnit.SECONDS));
        assertEquals(3, attemptCount.get());
    }

    @Test
    void testTaskFailsPermanentlyAfterMaxRetries() throws InterruptedException {
        AtomicInteger attemptCount = new AtomicInteger(0);
        CountDownLatch latch = new CountDownLatch(1);
        scheduler.submit(new Task("AlwaysFailTask", 5, 2, () -> {
            if (attemptCount.incrementAndGet() >= 3) {
                latch.countDown();
            }
            throw new RuntimeException("Always fails");
        }));
        latch.await(10, TimeUnit.SECONDS);
        assertEquals(3, attemptCount.get());
    }

    @Test
    void testMultipleTasksRunConcurrently() throws InterruptedException {
        int taskCount = 9;
        CountDownLatch latch = new CountDownLatch(taskCount);
        AtomicInteger completedCount = new AtomicInteger(0);
        for (int i = 0; i < taskCount; i++) {
            scheduler.submit(new Task("Task-" + i, i, 0, () -> {
                completedCount.incrementAndGet();
                latch.countDown();
            }));
        }
        assertTrue(latch.await(10, TimeUnit.SECONDS));
        assertEquals(taskCount, completedCount.get());
    }

    @Test
    void testTaskWithZeroRetriesFailsImmediately() throws InterruptedException {
        AtomicInteger attemptCount = new AtomicInteger(0);
        CountDownLatch latch = new CountDownLatch(1);
        scheduler.submit(new Task("NoRetryTask", 5, 0, () -> {
            attemptCount.incrementAndGet();
            latch.countDown();
            throw new RuntimeException("Fails immediately");
        }));
        latch.await(5, TimeUnit.SECONDS);
        assertEquals(1, attemptCount.get());
    }
}