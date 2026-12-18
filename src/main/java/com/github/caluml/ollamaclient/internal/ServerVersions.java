package com.github.caluml.ollamaclient.internal;

import com.github.caluml.ollamaclient.OllamaVersion;
import com.github.caluml.ollamaclient.ServerVersion;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;

/**
 * Works out which version of Ollama to check requests against, according to the client's {@link ServerVersion}.
 */
final class ServerVersions {

    private static final Logger log = LoggerFactory.getLogger(ServerVersions.class);

    private final ServerVersion serverVersion;
    private final Supplier<CompletableFuture<OllamaVersion>> askServer;
    private final AtomicReference<CompletableFuture<OllamaVersion>> detected = new AtomicReference<>();

    ServerVersions(ServerVersion serverVersion,
                   Supplier<CompletableFuture<OllamaVersion>> askServer) {
        this.serverVersion = serverVersion;
        this.askServer = askServer;
    }

    /**
     * @return the version to check requests against, or empty if every feature should be allowed
     */
    CompletableFuture<Optional<OllamaVersion>> versionToCheckAgainst() {
        CompletableFuture<Optional<OllamaVersion>> version = switch (serverVersion) {
            case ServerVersion.AssumeLatest ignored -> CompletableFuture.completedFuture(Optional.empty());
            case ServerVersion.Assume assume -> CompletableFuture.completedFuture(Optional.of(assume.version()));
            case ServerVersion.Detect ignored -> detectedVersion().thenApply(Optional::of);
        };
        return version.thenApply(ServerVersions::withoutDevelopmentBuilds);
    }

    /**
     * Asks the server once, and shares the answer. A failed attempt isn't remembered, so the next request asks again.
     */
    private CompletableFuture<OllamaVersion> detectedVersion() {
        CompletableFuture<OllamaVersion> existing = detected.get();
        if (existing != null && !existing.isCompletedExceptionally()) {
            return existing;
        }
        CompletableFuture<OllamaVersion> fresh = askServer.get()
                .whenComplete((version, failure) -> {
                    if (failure == null) {
                        log.debug("Detected Ollama server version {}", version);
                    }
                });
        detected.set(fresh);
        return fresh;
    }

    /**
     * A development build reports 0.0.0 whatever it contains, so the most likely truth is that it's recent.
     */
    private static Optional<OllamaVersion> withoutDevelopmentBuilds(Optional<OllamaVersion> version) {
        return version.filter(v -> !v.isDevelopmentBuild());
    }
}
