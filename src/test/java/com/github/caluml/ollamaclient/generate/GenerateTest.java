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
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.stream.IntStream;

import static com.github.caluml.ollamaclient.support.Futures.failureOf;
import static com.github.caluml.ollamaclient.support.Futures.resultOf;
import static com.github.caluml.ollamaclient.support.OllamaStubs.clientFor;
import static com.github.caluml.ollamaclient.support.OllamaStubs.generateFails;
import static com.github.caluml.ollamaclient.support.OllamaStubs.generateReturns;
import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.equalToJson;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;
import static org.assertj.core.api.Assertions.assertThat;

class GenerateTest {

    @RegisterExtension
    static WireMockExtension ollama = WireMockExtension.newInstance()
            .options(wireMockConfig().dynamicPort())
            .build();

    private OllamaClient client;

    @BeforeEach
    void setUp() {
        client = clientFor(ollama);
    }

    @Test
    void sendsTheMinimalRequestAsANonStreamingRequest() {
        // Given
        generateReturns(ollama, "generate/latest/response.json");
        GenerateRequest request = GenerateRequest.builder(ModelName.of("llama3.2"), Prompt.of("Why is the sky blue?"))
                .build();

        // When
        resultOf(client.generate(request));

        // Then
        ollama.verify(postRequestedFor(urlEqualTo("/api/generate"))
                .withHeader("Content-Type", equalTo("application/json"))
                .withRequestBody(equalToJson("""
                        {
                          "model": "llama3.2",
                          "prompt": "Why is the sky blue?",
                          "stream": false
                        }""")));
    }

    @Test
    void sendsEveryOptionalField() {
        // Given
        generateReturns(ollama, "generate/latest/response.json");
        GenerateRequest request = GenerateRequest.builder(ModelName.of("llava"), Prompt.of("Describe the image"))
                .withImage(Image.fromBytes("first".getBytes(StandardCharsets.UTF_8)))
                .withImage(Image.fromBase64("c2Vjb25k"))
                .withSystemPrompt("You are a terse assistant")
                .withSuffix("    return result")
                .withThinking(Thinking.DISABLED)
                .withFormat(Format.json())
                .withRaw(true)
                .withKeepAlive(KeepAlive.of(Duration.ofMinutes(10)))
                .withOptions(ModelOptions.builder()
                        .withTemperature(0.2)
                        .withSeed(42)
                        .withTopK(40)
                        .withTopP(0.9)
                        .withMinP(0.05)
                        .withContextLength(8192)
                        .withMaxTokens(256)
                        .withRepeatPenalty(1.1)
                        .withRepeatLastN(64)
                        .withPresencePenalty(0.5)
                        .withFrequencyPenalty(0.25)
                        .withStopSequence("\n\n")
                        .withStopSequence("END")
                        .build())
                .build();

        // When
        resultOf(client.generate(request));

        // Then
        ollama.verify(postRequestedFor(urlEqualTo("/api/generate"))
                .withRequestBody(equalToJson("""
                        {
                          "model": "llava",
                          "prompt": "Describe the image",
                          "stream": false,
                          "images": ["Zmlyc3Q=", "c2Vjb25k"],
                          "system": "You are a terse assistant",
                          "suffix": "    return result",
                          "think": false,
                          "format": "json",
                          "raw": true,
                          "keep_alive": "600000ms",
                          "options": {
                            "temperature": 0.2,
                            "seed": 42,
                            "top_k": 40,
                            "top_p": 0.9,
                            "min_p": 0.05,
                            "num_ctx": 8192,
                            "num_predict": 256,
                            "repeat_penalty": 1.1,
                            "repeat_last_n": 64,
                            "presence_penalty": 0.5,
                            "frequency_penalty": 0.25,
                            "stop": ["\\n\\n", "END"]
                          }
                        }""")));
    }

    @Test
    void sendsAJsonSchemaAsTheFormatForStructuredOutput() {
        // Given
        generateReturns(ollama, "generate/v0.5.7/response.json");
        GenerateRequest request = GenerateRequest.builder(ModelName.of("llama3.2"), Prompt.of("What colour is the sky?"))
                .withFormat(Format.schema("""
                        {"type": "object", "properties": {"colour": {"type": "string"}}, "required": ["colour"]}"""))
                .build();

        // When
        GenerateResponse response = resultOf(client.generate(request));

        // Then
        ollama.verify(postRequestedFor(urlEqualTo("/api/generate"))
                .withRequestBody(equalToJson("""
                        {
                          "model": "llama3.2",
                          "prompt": "What colour is the sky?",
                          "stream": false,
                          "format": {"type": "object", "properties": {"colour": {"type": "string"}}, "required": ["colour"]}
                        }""")));
        assertThat(response.response()).isEqualTo("{\"colour\": \"blue\"}");
    }

    @Test
    void sendsThinkLevelsAsStrings() {
        // Given
        generateReturns(ollama, "generate/latest/response.json");
        GenerateRequest request = GenerateRequest.builder(ModelName.of("gpt-oss:20b"), Prompt.of("Plan a trip"))
                .withThinking(Thinking.HIGH)
                .build();

        // When
        resultOf(client.generate(request));

        // Then
        ollama.verify(postRequestedFor(urlEqualTo("/api/generate"))
                .withRequestBody(equalToJson("""
                        {"model": "gpt-oss:20b", "prompt": "Plan a trip", "stream": false, "think": "high"}""")));
    }

    @Test
    void readsImagesFromFiles(@TempDir Path directory) throws IOException {
        // Given
        Path picture = directory.resolve("picture.png");
        Files.write(picture, new byte[]{1, 2, 3, 4});
        generateReturns(ollama, "generate/latest/response.json");
        GenerateRequest request = GenerateRequest.builder(ModelName.of("llava"), Prompt.of("What is this?"))
                .withImage(Image.fromPath(picture))
                .build();

        // When
        resultOf(client.generate(request));

        // Then
        ollama.verify(postRequestedFor(urlEqualTo("/api/generate"))
                .withRequestBody(equalToJson("""
                        {"model": "llava", "prompt": "What is this?", "stream": false, "images": ["AQIDBA=="]}""")));
    }

    @Test
    void sendsKeepAliveForeverAndUnloadImmediately() {
        // Given
        generateReturns(ollama, "generate/latest/response.json");
        GenerateRequest keepForever = GenerateRequest.builder(ModelName.of("llama3.2"), Prompt.of("Hi"))
                .withKeepAlive(KeepAlive.FOREVER)
                .build();
        GenerateRequest unloadNow = GenerateRequest.builder(ModelName.of("llama3.2"), Prompt.of("Bye"))
                .withKeepAlive(KeepAlive.UNLOAD_IMMEDIATELY)
                .build();

        // When
        resultOf(client.generate(keepForever));
        resultOf(client.generate(unloadNow));

        // Then
        ollama.verify(postRequestedFor(urlEqualTo("/api/generate"))
                .withRequestBody(equalToJson("""
                        {"model": "llama3.2", "prompt": "Hi", "stream": false, "keep_alive": -1}""")));
        ollama.verify(postRequestedFor(urlEqualTo("/api/generate"))
                .withRequestBody(equalToJson("""
                        {"model": "llama3.2", "prompt": "Bye", "stream": false, "keep_alive": 0}""")));
    }

    @Test
    void returnsEveryValueFromTheLatestResponseFormat() {
        // Given
        generateReturns(ollama, "generate/latest/response.json");

        // When
        GenerateResponse response = resultOf(client.generate(aRequest()));

        // Then
        assertThat(response.model()).isEqualTo(ModelName.of("llama3.2"));
        assertThat(response.createdAt()).isEqualTo(Instant.parse("2025-11-20T10:15:30.123456789Z"));
        assertThat(response.response()).isEqualTo("The sky is blue because of Rayleigh scattering.");
        assertThat(response.thinking()).isEmpty();
        assertThat(response.doneReason()).contains(DoneReason.STOP);
        assertThat(response.context()).containsExactly(128006, 9125, 128007);
        GenerateStatistics statistics = response.statistics();
        assertThat(statistics.totalDuration()).contains(Duration.ofNanos(5043500667L));
        assertThat(statistics.loadDuration()).contains(Duration.ofNanos(5025959L));
        assertThat(statistics.promptEvalCount()).contains(26);
        assertThat(statistics.promptEvalDuration()).contains(Duration.ofNanos(325953000L));
        assertThat(statistics.evalCount()).contains(290);
        assertThat(statistics.evalDuration()).contains(Duration.ofNanos(4709213000L));
        assertThat(response.rawJson()).contains("\"done_reason\": \"stop\"");
    }

    @Test
    void returnsThinkingFromThinkingModels() {
        // Given
        generateReturns(ollama, "generate/v0.9.0/thinking-response.json");

        // When
        GenerateResponse response = resultOf(client.generate(aRequest()));

        // Then
        assertThat(response.response()).isEqualTo("The sky is blue.");
        assertThat(response.thinking()).contains("The user asks about the sky. Rayleigh scattering explains it.");
        assertThat(response.context()).isEmpty();
    }

    @Test
    void reportsWhenGenerationStoppedBecauseOfTheTokenLimit() {
        // Given
        generateReturns(ollama, "generate/latest/length-limited-response.json");

        // When
        GenerateResponse response = resultOf(client.generate(aRequest()));

        // Then
        assertThat(response.doneReason()).contains(DoneReason.LENGTH);
        assertThat(response.statistics().promptEvalCount()).isEmpty();
        assertThat(response.statistics().promptEvalDuration()).isEmpty();
    }

    @Test
    void readsResponsesFromOldVersionsThatHaveNoDoneReason() {
        // Given an Ollama 0.1.x response, from before done_reason existed
        generateReturns(ollama, "generate/v0.1.20/response.json");

        // When
        GenerateResponse response = resultOf(client.generate(aRequest()));

        // Then
        assertThat(response.model()).isEqualTo(ModelName.of("llama2"));
        assertThat(response.response()).isEqualTo("The sky is blue because of Rayleigh scattering.");
        assertThat(response.doneReason()).isEmpty();
        assertThat(response.thinking()).isEmpty();
        assertThat(response.statistics().evalCount()).contains(237);
    }

    @Test
    void readsResponsesFromFutureVersionsWithUnknownFieldsAndValues() {
        // Given a response containing fields and a done_reason this library does not know about
        generateReturns(ollama, "generate/future/response.json");

        // When
        GenerateResponse response = resultOf(client.generate(aRequest()));

        // Then the known values are read, and the unknown ones are still available in the raw JSON
        assertThat(response.response()).isEqualTo("Blue.");
        assertThat(response.doneReason()).contains(DoneReason.UNKNOWN);
        assertThat(response.statistics().totalDuration()).contains(Duration.ofNanos(1000));
        assertThat(response.statistics().loadDuration()).isEmpty();
        assertThat(response.rawJson()).contains("some_new_field").contains("content_filter");
    }

    @Test
    void failsWithModelNotFoundWhenTheModelHasNotBeenPulled() {
        // Given
        generateFails(ollama, 404, """
                {"error":"model \\"llama9\\" not found, try pulling it first"}""");

        // When
        CompletableFuture<GenerateResponse> future = client.generate(aRequest());

        // Then
        assertThat(failureOf(future))
                .isInstanceOfSatisfying(ModelNotFoundException.class, e -> {
                    assertThat(e.httpStatus()).isEqualTo(404);
                    assertThat(e.errorMessage()).isEqualTo("model \"llama9\" not found, try pulling it first");
                    assertThat(e.getMessage()).contains("404").contains("llama9");
                });
    }

    @Test
    void failsWithTheServersErrorMessageOnABadRequest() {
        // Given
        generateFails(ollama, 400, """
                {"error":"invalid format: expected \\"json\\" or a JSON schema"}""");

        // When
        CompletableFuture<GenerateResponse> future = client.generate(aRequest());

        // Then
        assertThat(failureOf(future))
                .isExactlyInstanceOf(OllamaApiException.class)
                .hasMessageContaining("400")
                .hasMessageContaining("invalid format");
    }

    @Test
    void failsWithTheServersErrorMessageOnAServerError() {
        // Given
        generateFails(ollama, 500, """
                {"error":"llama runner process has terminated: signal: killed"}""");

        // When
        CompletableFuture<GenerateResponse> future = client.generate(aRequest());

        // Then
        assertThat(failureOf(future))
                .isInstanceOfSatisfying(OllamaApiException.class, e -> {
                    assertThat(e.httpStatus()).isEqualTo(500);
                    assertThat(e.errorMessage()).isEqualTo("llama runner process has terminated: signal: killed");
                });
    }

    @Test
    void failsWithTheBodyWhenAnErrorIsNotJson() {
        // Given a reverse proxy in front of Ollama returning HTML
        ollama.stubFor(post(urlEqualTo("/api/generate"))
                .willReturn(aResponse()
                        .withStatus(502)
                        .withHeader("Content-Type", "text/html")
                        .withBody("<html><body>Bad Gateway</body></html>")));

        // When
        CompletableFuture<GenerateResponse> future = client.generate(aRequest());

        // Then
        assertThat(failureOf(future))
                .isInstanceOfSatisfying(OllamaApiException.class, e -> {
                    assertThat(e.httpStatus()).isEqualTo(502);
                    assertThat(e.errorMessage()).contains("Bad Gateway");
                });
    }

    @Test
    void failsClearlyWhenTheResponseIsNotValidJson() {
        // Given
        ollama.stubFor(post(urlEqualTo("/api/generate"))
                .willReturn(aResponse().withStatus(200).withBody("{\"model\": \"llama3.2\", \"respo")));

        // When
        CompletableFuture<GenerateResponse> future = client.generate(aRequest());

        // Then
        assertThat(failureOf(future))
                .isInstanceOf(InvalidResponseException.class)
                .hasMessageContaining("/api/generate");
    }

    @Test
    void failsClearlyWhenARequiredFieldIsMissing() {
        // Given
        ollama.stubFor(post(urlEqualTo("/api/generate"))
                .willReturn(aResponse().withStatus(200).withBody("""
                        {"created_at": "2025-11-20T10:15:30Z", "response": "Hi", "done": true}""")));

        // When
        CompletableFuture<GenerateResponse> future = client.generate(aRequest());

        // Then
        assertThat(failureOf(future))
                .isInstanceOf(InvalidResponseException.class)
                .hasMessageContaining("model");
    }

    @Test
    void canBeUsedForManyRequestsConcurrently() {
        // Given
        generateReturns(ollama, "generate/latest/response.json");

        // When
        List<CompletableFuture<GenerateResponse>> futures = IntStream.range(0, 20)
                .mapToObj(i -> client.generate(aRequest()))
                .toList();

        // Then
        assertThat(futures).allSatisfy(future ->
                assertThat(resultOf(future).doneReason()).contains(DoneReason.STOP));
    }

    private static GenerateRequest aRequest() {
        return GenerateRequest.builder(ModelName.of("llama3.2"), Prompt.of("Why is the sky blue?")).build();
    }
}
