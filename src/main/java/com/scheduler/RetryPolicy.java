package com.scheduler;

public class RetryPolicy {
    private final long baseDelayMs;

    public RetryPolicy(long baseDelayMs) {
        this.baseDelayMs = baseDelayMs;
    }

    // Getter for the scheduler to use in logging
    public long getBaseDelayMs() {
        return baseDelayMs;
    }

    // Exponential backoff: delay doubles each retry
    public void waitBeforeRetry(int attempt) {
        long delay = baseDelayMs * (1L << attempt); // 200ms, 400ms, 800ms…
        try {
            Thread.sleep(delay);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}