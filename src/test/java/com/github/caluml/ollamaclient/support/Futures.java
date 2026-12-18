package com.github.caluml.ollamaclient.support;

import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

public final class Futures {

    private static final Duration WAIT = Duration.ofSeconds(10);

    private Futures() {
    }

    public static <T> T resultOf(CompletableFuture<T> future) {
        try {
            return future.get(WAIT.toMillis(), TimeUnit.MILLISECONDS);
        } catch (ExecutionException e) {
            throw new AssertionError("Expected the future to succeed, but it failed", e.getCause());
        } catch (InterruptedException | TimeoutException e) {
            throw new AssertionError("Future did not complete within " + WAIT, e);
        }
    }

    public static Throwable failureOf(CompletableFuture<?> future) {
        try {
            Object result = future.get(WAIT.toMillis(), TimeUnit.MILLISECONDS);
            throw new AssertionError("Expected the future to fail, but it completed with " + result);
        } catch (ExecutionException e) {
            return e.getCause();
        } catch (InterruptedException | TimeoutException e) {
            throw new AssertionError("Future did not complete within " + WAIT, e);
        }
    }
}
