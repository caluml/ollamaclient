package com.github.caluml.ollamaclient.internal;

import com.github.caluml.ollamaclient.OllamaTimeoutException;
import org.junit.jupiter.api.Test;

import java.net.URI;
import java.net.http.HttpConnectTimeoutException;
import java.time.Duration;
import java.util.concurrent.CompletionException;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * A connect timeout can't be produced reliably against a local fake server, so it is checked here directly.
 */
class HttpFailuresTest {

    @Test
    void turnsAConnectTimeoutIntoATimeoutNamingTheServerAndTheLimit() {
        // Given
        HttpFailures failures = new HttpFailures(
                URI.create("http://ollama.example.com:11434"),
                Duration.ofSeconds(10),
                Duration.ofMinutes(10));
        CompletionException failure = new CompletionException(new HttpConnectTimeoutException("HTTP connect timed out"));

        // When
        RuntimeException translated = failures.translate(failure, "/api/generate");

        // Then
        assertThat(translated)
                .isInstanceOf(OllamaTimeoutException.class)
                .hasMessageContaining("connect")
                .hasMessageContaining("http://ollama.example.com:11434/api/generate")
                .hasMessageContaining("PT10S")
                .hasRootCauseInstanceOf(HttpConnectTimeoutException.class);
    }
}
