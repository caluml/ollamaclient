package com.github.caluml.ollamaclient.internal;

import com.github.caluml.ollamaclient.InvalidResponseException;
import com.github.caluml.ollamaclient.ModelNotFoundException;
import com.github.caluml.ollamaclient.OllamaApiException;
import com.github.caluml.ollamaclient.OllamaClient;
import com.github.caluml.ollamaclient.OllamaVersion;
import com.github.caluml.ollamaclient.ServerVersion;
import com.github.caluml.ollamaclient.generate.GenerateChunk;
import com.github.caluml.ollamaclient.generate.GenerateRequest;
import com.github.caluml.ollamaclient.generate.GenerateResponse;
import com.github.caluml.ollamaclient.internal.generate.GenerateFeatures;
import com.github.caluml.ollamaclient.internal.generate.GenerateRequestJson;
import com.github.caluml.ollamaclient.internal.generate.GenerateResponseJson;
import com.github.caluml.ollamaclient.internal.generate.StreamedResponse;
import com.github.caluml.ollamaclient.internal.json.Json;
import com.github.caluml.ollamaclient.internal.json.JsonException;
import com.github.caluml.ollamaclient.internal.json.JsonObject;
import com.github.caluml.ollamaclient.internal.json.JsonString;
import com.github.caluml.ollamaclient.internal.json.JsonValue;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.net.ssl.SSLContext;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandler;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Iterator;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Talks to Ollama over HTTP using the JDK's {@link HttpClient}.
 */
public final class HttpOllamaClient implements OllamaClient {

    private static final Logger log = LoggerFactory.getLogger(HttpOllamaClient.class);

    private static final String GENERATE = "/api/generate";
    private static final String VERSION = "/api/version";
    private static final String USER_AGENT = "ollamaclient-java";
    private static final int MAX_ERROR_BODY_LENGTH = 500;

    private final URI baseUri;
    private final Duration responseTimeout;
    private final HttpClient httpClient;
    private final HttpFailures failures;
    private final ServerVersions serverVersions;

    public HttpOllamaClient(URI baseUri,
                            Optional<SSLContext> sslContext,
                            Duration connectTimeout,
                            Duration responseTimeout,
                            ServerVersion serverVersion) {
        this.baseUri = baseUri;
        this.responseTimeout = responseTimeout;
        HttpClient.Builder httpClientBuilder = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(connectTimeout);
        sslContext.ifPresent(httpClientBuilder::sslContext);
        this.httpClient = httpClientBuilder.build();
        this.failures = new HttpFailures(baseUri, connectTimeout, responseTimeout);
        this.serverVersions = new ServerVersions(serverVersion, this::version);
    }

    @Override
    public CompletableFuture<GenerateResponse> generate(GenerateRequest request) {
        Objects.requireNonNull(request, "request must not be null");
        return requireSupported(request)
                .thenCompose(supported -> post(GENERATE, GenerateRequestJson.write(request, false), BodyHandlers.ofString()))
                .thenApply(this::readGenerateResponse)
                .exceptionally(failure -> {
                    throw failures.translate(failure, GENERATE);
                });
    }

    @Override
    public CompletableFuture<GenerateResponse> generateStreaming(GenerateRequest request,
                                                                 Consumer<GenerateChunk> chunkConsumer) {
        Objects.requireNonNull(request, "request must not be null");
        Objects.requireNonNull(chunkConsumer, "chunkConsumer must not be null");
        return requireSupported(request)
                .thenCompose(supported -> post(GENERATE, GenerateRequestJson.write(request, true), BodyHandlers.ofLines()))
                .thenApply(response -> readGenerateStream(response, chunkConsumer))
                .exceptionally(failure -> {
                    throw failures.translate(failure, GENERATE);
                });
    }

    @Override
    public CompletableFuture<OllamaVersion> version() {
        HttpRequest request = requestTo(VERSION).GET().build();
        log.debug("Asking Ollama at {} for its version", baseUri);
        return httpClient.sendAsync(request, BodyHandlers.ofString())
                .thenApply(this::readVersion)
                .exceptionally(failure -> {
                    throw failures.translate(failure, VERSION);
                });
    }

    private CompletableFuture<Void> requireSupported(GenerateRequest request) {
        return serverVersions.versionToCheckAgainst()
                .thenAccept(version -> version.ifPresent(v -> GenerateFeatures.requireSupported(request, v)));
    }

    private <T> CompletableFuture<HttpResponse<T>> post(String path,
                                                        String json,
                                                        BodyHandler<T> bodyHandler) {
        HttpRequest request = requestTo(path)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json, StandardCharsets.UTF_8))
                .build();
        log.debug("Sending POST {} to Ollama at {}", path, baseUri);
        return httpClient.sendAsync(request, bodyHandler);
    }

    private HttpRequest.Builder requestTo(String path) {
        return HttpRequest.newBuilder(baseUri.resolve(path))
                .timeout(responseTimeout)
                .header("User-Agent", USER_AGENT)
                .header("Accept", "application/json, application/x-ndjson");
    }

    private GenerateResponse readGenerateResponse(HttpResponse<String> response) {
        if (response.statusCode() != 200) {
            throw generateError(response.statusCode(), response.body());
        }
        JsonObject message = parseObject(GENERATE, response.body());
        failIfError(message, response.statusCode());
        try {
            return GenerateResponseJson.response(message, response.body());
        } catch (JsonException e) {
            throw unexpectedResponse(GENERATE, e);
        }
    }

    /**
     * Ollama streams one JSON object per line, the last having {@code "done": true}. An error part way through
     * arrives as a line with an {@code "error"} member instead.
     */
    private GenerateResponse readGenerateStream(HttpResponse<Stream<String>> response,
                                                Consumer<GenerateChunk> chunkConsumer) {
        try (Stream<String> lines = response.body()) {
            if (response.statusCode() != 200) {
                throw generateError(response.statusCode(), lines.collect(Collectors.joining("\n")));
            }
            StreamedResponse streamed = new StreamedResponse();
            Iterator<String> nonBlankLines = lines.filter(line -> !line.isBlank()).iterator();
            while (nonBlankLines.hasNext()) {
                String line = nonBlankLines.next();
                JsonObject message = parseObject(GENERATE, line);
                failIfError(message, response.statusCode());
                GenerateChunk chunk = readChunk(message);
                streamed.add(chunk);
                chunkConsumer.accept(chunk);
                if (GenerateResponseJson.isDone(message)) {
                    return completeStream(streamed, message, line);
                }
            }
            throw new InvalidResponseException(
                    "The stream from Ollama at " + endpoint(GENERATE) + " ended before Ollama said it was done");
        }
    }

    private GenerateChunk readChunk(JsonObject message) {
        try {
            return GenerateResponseJson.chunk(message);
        } catch (JsonException e) {
            throw unexpectedResponse(GENERATE, e);
        }
    }

    private GenerateResponse completeStream(StreamedResponse streamed,
                                            JsonObject finalMessage,
                                            String rawJson) {
        try {
            return streamed.complete(finalMessage, rawJson);
        } catch (JsonException e) {
            throw unexpectedResponse(GENERATE, e);
        }
    }

    private OllamaVersion readVersion(HttpResponse<String> response) {
        if (response.statusCode() != 200) {
            throw new OllamaApiException(endpoint(VERSION), response.statusCode(), errorMessageFrom(response.body()));
        }
        String version;
        try {
            version = parseObject(VERSION, response.body()).requiredString("version");
        } catch (JsonException e) {
            throw unexpectedResponse(VERSION, e);
        }
        try {
            return OllamaVersion.parse(version);
        } catch (IllegalArgumentException e) {
            throw new InvalidResponseException(
                    "Ollama at " + endpoint(VERSION) + " reported a version this library doesn't understand: " + e.getMessage(), e);
        }
    }

    private OllamaApiException generateError(int status,
                                             String body) {
        String errorMessage = errorMessageFrom(body);
        if (status == 404) {
            return new ModelNotFoundException(endpoint(GENERATE), errorMessage);
        }
        return new OllamaApiException(endpoint(GENERATE), status, errorMessage);
    }

    private void failIfError(JsonObject message,
                             int status) {
        Optional<String> error = message.get("error").map(HttpOllamaClient::errorText);
        if (error.isPresent()) {
            throw new OllamaApiException(endpoint(GENERATE), status, error.get());
        }
    }

    /**
     * Ollama describes errors as {@code {"error": "..."}}, but something else in between (such as a reverse
     * proxy) may not, so fall back to the start of the body.
     */
    private static String errorMessageFrom(String body) {
        if (body.isBlank()) {
            return "(the response body was empty)";
        }
        try {
            if (Json.parse(body) instanceof JsonObject object && object.get("error").isPresent()) {
                return errorText(object.get("error").get());
            }
        } catch (JsonException e) {
            log.debug("Ollama's error response was not JSON", e);
        }
        return truncate(body);
    }

    private static String errorText(JsonValue error) {
        return error instanceof JsonString text ? text.value() : Json.write(error);
    }

    private JsonObject parseObject(String path,
                                   String json) {
        JsonValue value;
        try {
            value = Json.parse(json);
        } catch (JsonException e) {
            throw new InvalidResponseException(
                    "Ollama at " + endpoint(path) + " returned invalid JSON (" + e.getMessage() + "): " + truncate(json), e);
        }
        if (value instanceof JsonObject object) {
            return object;
        }
        throw new InvalidResponseException(
                "Ollama at " + endpoint(path) + " returned JSON that isn't an object: " + truncate(json));
    }

    private InvalidResponseException unexpectedResponse(String path,
                                                        JsonException e) {
        return new InvalidResponseException(
                "Ollama at " + endpoint(path) + " returned a response this library doesn't understand: " + e.getMessage(), e);
    }

    private String endpoint(String path) {
        return baseUri + path;
    }

    private static String truncate(String text) {
        return text.length() <= MAX_ERROR_BODY_LENGTH ? text : text.substring(0, MAX_ERROR_BODY_LENGTH) + "...";
    }
}
