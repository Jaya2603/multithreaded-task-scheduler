package com.scheduler;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

public class TaskScheduler {

    private static final Logger log = LoggerFactory.getLogger(TaskScheduler.class);

    private final ThreadPoolExecutor executor;
    private final RetryPolicy retryPolicy;

    private final AtomicInteger successCount = new AtomicInteger();
    private final AtomicInteger failCount    = new AtomicInteger();
    private final AtomicInteger retryCount   = new AtomicInteger();

    public TaskScheduler(int threadPoolSize, RetryPolicy retryPolicy) {
        this.retryPolicy = retryPolicy;

        ThreadFactory threadFactory = new ThreadFactory() {
            private final AtomicInteger threadId = new AtomicInteger(1);
            @Override
            public Thread newThread(Runnable r) {
                Thread t = new Thread(r, "TaskWorker-" + threadId.getAndIncrement());
                t.setDaemon(false);
                return t;
            }
        };

        this.executor = new ThreadPoolExecutor(
                threadPoolSize, threadPoolSize,
                0L, TimeUnit.MILLISECONDS,
                new PriorityBlockingQueue<Runnable>(),
                threadFactory
        );
        log.info("TaskScheduler initialized with {} core threads. Ready for tasks.", threadPoolSize);
    }

    public void submit(Task task) {
        executor.execute(new TaskWrapper(task));
    }

    private class TaskWrapper implements Runnable, Comparable<TaskWrapper> {
        private final Task task;

        public TaskWrapper(Task task) {
            this.task = task;
        }

        @Override
        public void run() {
            try {
                log.info("[{}] STARTED (Priority: {})", task.getId(), task.getPriority());
                task.run();
                task.setStatus(TaskStatus.SUCCESS);
                successCount.incrementAndGet();
                log.info("[{}] COMPLETED successfully", task.getId());
            } catch (Exception e) {
                handleFailure(task, e);
            }
        }

        @Override
        public int compareTo(TaskWrapper other) {
            return this.task.compareTo(other.task);
        }
    }

    private void handleFailure(Task task, Exception e) {
        log.error("[{}] FAILED: {}", task.getId(), e.getMessage());

        if (task.canRetry()) {
            task.setStatus(TaskStatus.RETRYING);
            task.incrementRetry();
            retryCount.incrementAndGet();

            // --- ENHANCED LOGGING ---
            long delay = retryPolicy.getBaseDelayMs() * (1L << task.getRetryCount());
            log.warn("[{}] RETRYING (Attempt {}). Waiting for {}ms...", task.getId(), task.getRetryCount(), delay);

            retryPolicy.waitBeforeRetry(task.getRetryCount());

            log.info("[{}] RE-QUEUED for execution", task.getId());
            submit(task);
        } else {
            task.setStatus(TaskStatus.FAILED);
            failCount.incrementAndGet();
            log.error("[{}] PERMANENTLY FAILED after {} retries", task.getId(), task.getRetryCount());
        }
    }

    public void shutdown() {
        log.info("All tasks submitted. Initiating graceful shutdown...");
        executor.shutdown();
        try {
            if (!executor.awaitTermination(30, TimeUnit.SECONDS)) {
                log.warn("Tasks did not finish in time. Forcing shutdown.");
                executor.shutdownNow();
            }
        } catch (InterruptedException e) {
            executor.shutdownNow();
            Thread.currentThread().interrupt();
        }
        printStats();
    }

    // --- ENHANCED FINAL REPORT ---
    private void printStats() {
        // Use System.out for the final report to avoid log prefixes
        System.out.println("\n\n" + "=".repeat(60));
        System.out.println("            ENTERPRISE TASK SCHEDULER: FINAL REPORT");
        System.out.println("=".repeat(60));
        System.out.printf("  - Tasks Succeeded : %d%n", successCount.get());
        System.out.printf("  - Tasks Failed    : %d%n", failCount.get());
        System.out.printf("  - Total Retries   : %d%n", retryCount.get());
        System.out.println("=".repeat(60) + "\n");
    }
}