package com.scheduler;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

public class Task implements Comparable<Task>, Runnable {

    private final String id;
    private final int priority;           // higher = runs first
    private final int maxRetries;
    private final AtomicInteger retryCount = new AtomicInteger(0);
    private final AtomicReference<TaskStatus> status =
            new AtomicReference<>(TaskStatus.PENDING);
    private final Runnable work;

    public Task(String name, int priority, int maxRetries, Runnable work) {
        this.id = name + "-" + UUID.randomUUID().toString().substring(0, 6);
        this.priority = priority;
        this.maxRetries = maxRetries;
        this.work = work;
    }

    @Override
    public void run() {
        status.set(TaskStatus.RUNNING);
        work.run();
    }

    @Override
    public int compareTo(Task other) {
        return Integer.compare(other.priority, this.priority); // descending
    }

    public boolean canRetry() { return retryCount.get() < maxRetries; }
    public void incrementRetry() { retryCount.incrementAndGet(); }
    public int getRetryCount() { return retryCount.get(); }

    public void setStatus(TaskStatus s) { status.set(s); }
    public TaskStatus getStatus() { return status.get(); }

    public String getId() { return id; }
    public int getPriority() { return priority; }

    @Override
    public String toString() {
        return String.format("[Task %s | P%d | %s | retries=%d]",
                id, priority, status.get(), retryCount.get());
    }
}