package com.github.caluml.ollamaclient.generate;

import com.github.caluml.ollamaclient.InvalidResponseException;
import com.github.caluml.ollamaclient.ModelName;
import com.github.caluml.ollamaclient.ModelNotFoundException;
import com.github.caluml.ollamaclient.OllamaApiException;
import com.github.caluml.ollamaclient.OllamaClient;
import com.github.tomakehurst.wiremock.junit5.WireMockExtension;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CopyOnWriteArrayList;

import static com.github.caluml.ollamaclient.support.Futures.failureOf;
import static com.github.caluml.ollamaclient.support.Futures.resultOf;
import static com.github.caluml.ollamaclient.support.OllamaStubs.clientFor;
import static com.github.caluml.ollamaclient.support.OllamaStubs.generateFails;
import static com.github.caluml.ollamaclient.support.OllamaStubs.generateStreams;
import static com.github.tomakehurst.wiremock.client.WireMock.equalToJson;
import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;
import static org.assertj.core.api.Assertions.assertThat;

class GenerateStreamingTest {

    @RegisterExtension
    static WireMockExtension ollama = WireMockExtension.newInstance()
            .options(wireMockConfig().dynamicPort())
            .build();

    private OllamaClient client;
    private List<GenerateChunk> chunks;

    @BeforeEach
    void setUp() {
        client = clientFor(ollama);
        chunks = new CopyOnWriteArrayList<>();
    }

    @Test
    void sendsAStreamingRequest() {
        // Given
        generateStreams(ollama, "generate/latest/stream.ndjson");

        // When
        resultOf(client.generateStreaming(aRequest(), chunks::add));

        // Then
        ollama.verify(postRequestedFor(urlEqualTo("/api/generate"))
                .withRequestBody(equalToJson("""
                        {"model": "llama3.2", "prompt": "Why is the sky blue?", "stream": true}""")));
    }

    @Test
    void deliversEachChunkInOrderAsItArrives() {
        // Given
        generateStreams(ollama, "generate/latest/stream.ndjson");

        // When
        resultOf(client.generateStreaming(aRequest(), chunks::add));

        // Then
        assertThat(chunks).extracting(GenerateChunk::response)
                .containsExactly("The", " sky", " is blue.", "");
        assertThat(chunks.getFirst().model()).isEqualTo(ModelName.of("llama3.2"));
        assertThat(chunks.getFirst().createdAt()).isEqualTo(Instant.parse("2025-11-20T10:15:30.1Z"));
        assertThat(chunks.getFirst().thinking()).isEmpty();
    }

    @Test
    void completesWithTheWholeResponseAndTheFinalStatistics() {
        // Given
        generateStreams(ollama, "generate/latest/stream.ndjson");

        // When
        GenerateResponse response = resultOf(client.generateStreaming(aRequest(), chunks::add));

        // Then
        assertThat(response.model()).isEqualTo(ModelName.of("llama3.2"));
        assertThat(response.createdAt()).isEqualTo(Instant.parse("2025-11-20T10:15:30.4Z"));
        assertThat(response.response()).isEqualTo("The sky is blue.");
        assertThat(response.thinking()).isEmpty();
        assertThat(response.doneReason()).contains(DoneReason.STOP);
        assertThat(response.context()).containsExactly(1, 2, 3);
        assertThat(response.statistics().evalCount()).contains(3);
        assertThat(response.statistics().totalDuration()).contains(Duration.ofNanos(5043500667L));
        assertThat(response.rawJson()).contains("\"done\":true");
    }

    @Test
    void streamsThinkingSeparatelyFromTheResponse() {
        // Given
        generateStreams(ollama, "generate/v0.9.0/thinking-stream.ndjson");

        // When
        GenerateResponse response = resultOf(client.generateStreaming(aRequest(), chunks::add));

        // Then
        assertThat(chunks).extracting(GenerateChunk::thinking)
                .containsExactly(
                        Optional.of("Rayleigh"),
                        Optional.of(" scattering."),
                        Optional.empty(),
                        Optional.empty(),
                        Optional.empty());
        assertThat(response.thinking()).contains("Rayleigh scattering.");
        assertThat(response.response()).isEqualTo("Blue.");
    }

    @Test
    void failsWhenOllamaReportsAnErrorPartWayThroughTheStream() {
        // Given
        generateStreams(ollama, "generate/errors/stream-with-error.ndjson");

        // When
        CompletableFuture<GenerateResponse> future = client.generateStreaming(aRequest(), chunks::add);

        // Then
        assertThat(failureOf(future))
                .isInstanceOfSatisfying(OllamaApiException.class, e ->
                        assertThat(e.errorMessage()).isEqualTo("an error was encountered while running the model: unexpected EOF"));
        assertThat(chunks).extracting(GenerateChunk::response).containsExactly("The");
    }

    @Test
    void failsWhenTheStreamEndsBeforeOllamaSaysItIsDone() {
        // Given
        generateStreams(ollama, "generate/errors/stream-truncated.ndjson");

        // When
        CompletableFuture<GenerateResponse> future = client.generateStreaming(aRequest(), chunks::add);

        // Then
        assertThat(failureOf(future))
                .isInstanceOf(InvalidResponseException.class)
                .hasMessageContaining("ended before");
        assertThat(chunks).hasSize(2);
    }

    @Test
    void failsWithModelNotFoundBeforeStreaming() {
        // Given
        generateFails(ollama, 404, """
                {"error":"model 'llama9' not found"}""");

        // When
        CompletableFuture<GenerateResponse> future = client.generateStreaming(aRequest(), chunks::add);

        // Then
        assertThat(failureOf(future)).isInstanceOf(ModelNotFoundException.class);
        assertThat(chunks).isEmpty();
    }

    @Test
    void failsWithTheCallersOwnExceptionWhenTheChunkConsumerThrows() {
        // Given
        generateStreams(ollama, "generate/latest/stream.ndjson");
        IllegalStateException problem = new IllegalStateException("UI has gone away");

        // When
        CompletableFuture<GenerateResponse> future = client.generateStreaming(aRequest(), chunk -> {
            throw problem;
        });

        // Then
        assertThat(failureOf(future)).isSameAs(problem);
    }

    private static GenerateRequest aRequest() {
        return GenerateRequest.builder(ModelName.of("llama3.2"), Prompt.of("Why is the sky blue?")).build();
    }
}
