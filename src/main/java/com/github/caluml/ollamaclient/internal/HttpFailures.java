package com.github.caluml.ollamaclient.internal;

import com.github.caluml.ollamaclient.OllamaConnectionException;
import com.github.caluml.ollamaclient.OllamaException;
import com.github.caluml.ollamaclient.OllamaTimeoutException;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.ConnectException;
import java.net.URI;
import java.net.http.HttpConnectTimeoutException;
import java.net.http.HttpTimeoutException;
import java.time.Duration;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutionException;

/**
 * Turns the failures of an asynchronous HTTP call into this library's exceptions, naming the server and the
 * limit that was hit, so callers don't need to know about {@code java.net.http}.
 */
public final class HttpFailures {

    private final URI baseUri;
    private final Duration connectTimeout;
    private final Duration responseTimeout;

    public HttpFailures(URI baseUri,
                        Duration connectTimeout,
                        Duration responseTimeout) {
        this.baseUri = baseUri;
        this.connectTimeout = connectTimeout;
        this.responseTimeout = responseTimeout;
    }

    /**
     * Exceptions that are already this library's, and those thrown by the caller's own code, are returned as
     * they are.
     */
    public RuntimeException translate(Throwable failure,
                                      String path) {
        Throwable cause = unwrap(failure);
        String endpoint = baseUri + path;
        return switch (cause) {
            case OllamaException e -> e;
            case HttpConnectTimeoutException e -> new OllamaTimeoutException(
                    "Could not connect to Ollama at " + endpoint + " within the connect timeout of " + connectTimeout, e);
            case HttpTimeoutException e -> new OllamaTimeoutException(
                    "Ollama at " + endpoint + " did not respond within the response timeout of " + responseTimeout, e);
            case ConnectException e -> new OllamaConnectionException(
                    "Could not connect to Ollama at " + endpoint + ": is it running, and listening on that host and port?", e);
            case IOException e -> new OllamaConnectionException(
                    "Lost the connection to Ollama at " + endpoint + ": " + e, e);
            case RuntimeException e -> e;
            case Error e -> throw e;
            default -> new OllamaException("Unexpected failure calling Ollama at " + endpoint, cause);
        };
    }

    private static Throwable unwrap(Throwable failure) {
        Throwable current = failure;
        while (isWrapper(current) && current.getCause() != null) {
            current = current.getCause();
        }
        return current;
    }

    private static boolean isWrapper(Throwable throwable) {
        return throwable instanceof CompletionException
                || throwable instanceof ExecutionException
                || throwable instanceof UncheckedIOException;
    }
}
