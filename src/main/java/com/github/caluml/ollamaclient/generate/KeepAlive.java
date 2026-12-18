package com.github.caluml.ollamaclient.generate;

import java.time.Duration;
import java.util.Objects;

/**
 * How long Ollama keeps the model loaded in memory after the request. Ollama's default is 5 minutes.
 */
public final class KeepAlive {

    public static final KeepAlive FOREVER = new KeepAlive(Duration.ofSeconds(-1));
    public static final KeepAlive UNLOAD_IMMEDIATELY = new KeepAlive(Duration.ZERO);

    private final Duration duration;

    private KeepAlive(Duration duration) {
        this.duration = duration;
    }

    public static KeepAlive of(Duration duration) {
        Objects.requireNonNull(duration, "keep alive duration must not be null");
        if (duration.isNegative()) {
            throw new IllegalArgumentException(
                    "keep alive duration must not be negative, but was " + duration + ": use KeepAlive.FOREVER");
        }
        return new KeepAlive(duration);
    }

    public boolean isForever() {
        return this == FOREVER;
    }

    /**
     * How long to keep the model loaded. Meaningless when {@link #isForever()}.
     */
    public Duration duration() {
        return duration;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof KeepAlive keepAlive && duration.equals(keepAlive.duration);
    }

    @Override
    public int hashCode() {
        return duration.hashCode();
    }

    @Override
    public String toString() {
        return isForever() ? "KeepAlive[forever]" : "KeepAlive[" + duration + "]";
    }
}
