package com.github.caluml.ollamaclient;

import com.github.caluml.ollamaclient.internal.HttpOllamaClient;

import javax.net.ssl.SSLContext;
import java.net.URI;
import java.time.Duration;
import java.util.Objects;
import java.util.Optional;

/**
 * Configures an {@link OllamaClient}. Every setting has a default, so {@code OllamaClient.builder().build()}
 * talks to Ollama on {@code http://localhost:11434}.
 */
public final class OllamaClientBuilder {

    public static final String DEFAULT_HOST = "localhost";
    public static final int DEFAULT_PORT = 11434;
    public static final Duration DEFAULT_CONNECT_TIMEOUT = Duration.ofSeconds(10);
    /**
     * Loading a large model and generating a long answer on a CPU can take minutes.
     */
    public static final Duration DEFAULT_RESPONSE_TIMEOUT = Duration.ofMinutes(10);

    private String host = DEFAULT_HOST;
    private int port = DEFAULT_PORT;
    private boolean ssl = false;
    private SSLContext sslContext;
    private Duration connectTimeout = DEFAULT_CONNECT_TIMEOUT;
    private Duration responseTimeout = DEFAULT_RESPONSE_TIMEOUT;
    private ServerVersion serverVersion = ServerVersion.assumeLatest();

    OllamaClientBuilder() {
    }

    /**
     * The host name or IP address of the Ollama server, without a scheme or port. Defaults to {@code localhost}.
     */
    public OllamaClientBuilder withHost(String host) {
        Objects.requireNonNull(host, "host must not be null");
        if (host.isBlank()) {
            throw new IllegalArgumentException("host must not be blank");
        }
        if (host.contains("://")) {
            throw new IllegalArgumentException(
                    "host must not include a scheme, but was \"" + host + "\": use withSsl(true) for https");
        }
        if (hasPort(host)) {
            throw new IllegalArgumentException(
                    "host must not include a port, but was \"" + host + "\": use withPort(...)");
        }
        this.host = host;
        return this;
    }

    /**
     * The port Ollama listens on. Defaults to {@code 11434}.
     */
    public OllamaClientBuilder withPort(int port) {
        if (port < 1 || port > 65_535) {
            throw new IllegalArgumentException("port must be between 1 and 65535, but was " + port);
        }
        this.port = port;
        return this;
    }

    /**
     * Whether to use https rather than http. Defaults to {@code false}, as Ollama itself only serves http.
     */
    public OllamaClientBuilder withSsl(boolean ssl) {
        this.ssl = ssl;
        return this;
    }

    /**
     * The SSL context for https, e.g. one that trusts a private certificate authority. Defaults to the JVM's.
     * Requires {@code withSsl(true)}.
     */
    public OllamaClientBuilder withSslContext(SSLContext sslContext) {
        this.sslContext = Objects.requireNonNull(sslContext, "sslContext must not be null");
        return this;
    }

    /**
     * How long to wait to establish a connection. Defaults to 10 seconds.
     */
    public OllamaClientBuilder withConnectTimeout(Duration connectTimeout) {
        this.connectTimeout = requirePositive(connectTimeout, "connectTimeout");
        return this;
    }

    /**
     * How long to wait for Ollama to start responding. Defaults to 10 minutes.
     * <p>
     * For {@link OllamaClient#generate} this is effectively the time allowed for the whole generation, as Ollama
     * only responds once it has finished. For {@link OllamaClient#generateStreaming} it is the time allowed until
     * the first chunk.
     */
    public OllamaClientBuilder withResponseTimeout(Duration responseTimeout) {
        this.responseTimeout = requirePositive(responseTimeout, "responseTimeout");
        return this;
    }

    /**
     * Which version of Ollama the server runs, so requests using features it doesn't have fail fast with an
     * {@link UnsupportedFeatureException} instead of being silently ignored. Defaults to
     * {@link ServerVersion#assumeLatest()}.
     */
    public OllamaClientBuilder withServerVersion(ServerVersion serverVersion) {
        this.serverVersion = Objects.requireNonNull(serverVersion, "serverVersion must not be null");
        return this;
    }

    public OllamaClient build() {
        if (sslContext != null && !ssl) {
            throw new IllegalStateException("An SSL context was given, but SSL is not enabled: call withSsl(true)");
        }
        URI baseUri = URI.create((ssl ? "https" : "http") + "://" + hostForUri() + ":" + port);
        return new HttpOllamaClient(
                baseUri,
                Optional.ofNullable(sslContext),
                connectTimeout,
                responseTimeout,
                serverVersion);
    }

    private String hostForUri() {
        boolean ipv6Literal = host.contains(":");
        return ipv6Literal && !host.startsWith("[") ? "[" + host + "]" : host;
    }

    private static boolean hasPort(String host) {
        boolean ipv6Literal = host.chars().filter(c -> c == ':').count() > 1;
        return !ipv6Literal && host.contains(":");
    }

    private static Duration requirePositive(Duration duration,
                                            String name) {
        Objects.requireNonNull(duration, name + " must not be null");
        if (duration.isNegative() || duration.isZero()) {
            throw new IllegalArgumentException(name + " must be positive, but was " + duration);
        }
        return duration;
    }
}
