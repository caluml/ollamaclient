package com.github.caluml.ollamaclient;

import java.util.Objects;

/**
 * How the client knows which version of Ollama the server runs. Newer Ollama features (such as thinking) are
 * silently ignored by older servers, so the client refuses requests that use a feature the server lacks.
 */
public sealed interface ServerVersion {

    /**
     * Assume the server is up to date: every feature is allowed, and the server is never asked its version.
     */
    static ServerVersion assumeLatest() {
        return new AssumeLatest();
    }

    /**
     * Assume the server runs this version, without asking it.
     */
    static ServerVersion assume(OllamaVersion version) {
        return new Assume(version);
    }

    /**
     * Ask the server for its version before the first request that needs it, and remember the answer for the
     * lifetime of the client.
     */
    static ServerVersion detect() {
        return new Detect();
    }

    record AssumeLatest() implements ServerVersion {
    }

    record Assume(OllamaVersion version) implements ServerVersion {

        public Assume {
            Objects.requireNonNull(version, "version must not be null");
        }
    }

    record Detect() implements ServerVersion {
    }
}
