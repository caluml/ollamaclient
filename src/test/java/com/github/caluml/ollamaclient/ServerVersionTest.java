package com.github.caluml.ollamaclient;

import com.github.caluml.ollamaclient.generate.Format;
import com.github.caluml.ollamaclient.generate.GenerateRequest;
import com.github.caluml.ollamaclient.generate.GenerateResponse;
import com.github.caluml.ollamaclient.generate.Prompt;
import com.github.caluml.ollamaclient.generate.Thinking;
import com.github.tomakehurst.wiremock.junit5.WireMockExtension;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

import java.util.concurrent.CompletableFuture;

import static com.github.caluml.ollamaclient.support.Futures.failureOf;
import static com.github.caluml.ollamaclient.support.Futures.resultOf;
import static com.github.caluml.ollamaclient.support.OllamaStubs.clientFor;
import static com.github.caluml.ollamaclient.support.OllamaStubs.generateReturns;
import static com.github.caluml.ollamaclient.support.OllamaStubs.versionReturns;
import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;
import static org.assertj.core.api.Assertions.assertThat;

class ServerVersionTest {

    @RegisterExtension
    static WireMockExtension ollama = WireMockExtension.newInstance()
            .options(wireMockConfig().dynamicPort())
            .build();

    @Test
    void returnsTheServersVersion() {
        // Given
        versionReturns(ollama, "0.5.7");

        // When
        OllamaVersion version = resultOf(clientFor(ollama).version());

        // Then
        assertThat(version).isEqualTo(OllamaVersion.parse("0.5.7"));
        assertThat(version.major()).isZero();
        assertThat(version.minor()).isEqualTo(5);
        assertThat(version.patch()).isEqualTo(7);
    }

    @Test
    void returnsPreReleaseVersions() {
        // Given
        versionReturns(ollama, "0.12.0-rc1");

        // When
        OllamaVersion version = resultOf(clientFor(ollama).version());

        // Then
        assertThat(version.toString()).isEqualTo("0.12.0-rc1");
        assertThat(version.isAtLeast(OllamaVersion.parse("0.12.0"))).isTrue();
    }

    @Test
    void failsWhenTheVersionCannotBeUnderstood() {
        // Given
        versionReturns(ollama, "banana");

        // When
        CompletableFuture<OllamaVersion> future = clientFor(ollama).version();

        // Then
        assertThat(failureOf(future))
                .isInstanceOf(InvalidResponseException.class)
                .hasMessageContaining("banana");
    }

    @Test
    void assumesTheLatestVersionByDefaultSoEveryFeatureIsAllowedWithoutAskingTheServer() {
        // Given
        generateReturns(ollama, "generate/latest/response.json");

        // When
        resultOf(clientFor(ollama).generate(aThinkingRequest()));

        // Then
        ollama.verify(0, getRequestedFor(urlEqualTo("/api/version")));
        ollama.verify(1, postRequestedFor(urlEqualTo("/api/generate")));
    }

    @Test
    void refusesThinkingOnAnAssumedServerVersionThatDoesNotSupportIt() {
        // Given
        OllamaClient client = clientAssuming("0.8.0");

        // When
        CompletableFuture<GenerateResponse> future = client.generate(aThinkingRequest());

        // Then
        assertThat(failureOf(future))
                .isInstanceOfSatisfying(UnsupportedFeatureException.class, e -> {
                    assertThat(e.requiredVersion()).isEqualTo(OllamaVersion.parse("0.9.0"));
                    assertThat(e.serverVersion()).isEqualTo(OllamaVersion.parse("0.8.0"));
                    assertThat(e.getMessage()).contains("think").contains("0.9.0").contains("0.8.0");
                });
        ollama.verify(0, postRequestedFor(urlEqualTo("/api/generate")));
    }

    @Test
    void refusesAJsonSchemaFormatOnAnAssumedServerVersionThatDoesNotSupportIt() {
        // Given
        OllamaClient client = clientAssuming("0.4.7");
        GenerateRequest request = GenerateRequest.builder(ModelName.of("llama3.2"), Prompt.of("Colour?"))
                .withFormat(Format.schema("{\"type\": \"object\"}"))
                .build();

        // When
        CompletableFuture<GenerateResponse> future = client.generate(request);

        // Then
        assertThat(failureOf(future))
                .isInstanceOf(UnsupportedFeatureException.class)
                .hasMessageContaining("0.5.0");
        ollama.verify(0, postRequestedFor(urlEqualTo("/api/generate")));
    }

    @Test
    void allowsTheJsonFormatOnOldServers() {
        // Given
        generateReturns(ollama, "generate/v0.1.20/response.json");
        OllamaClient client = clientAssuming("0.1.20");
        GenerateRequest request = GenerateRequest.builder(ModelName.of("llama2"), Prompt.of("Colour?"))
                .withFormat(Format.json())
                .build();

        // When
        GenerateResponse response = resultOf(client.generate(request));

        // Then
        assertThat(response.model()).isEqualTo(ModelName.of("llama2"));
    }

    @Test
    void allowsFeaturesOnAnAssumedServerVersionThatSupportsThem() {
        // Given
        generateReturns(ollama, "generate/v0.9.0/thinking-response.json");
        OllamaClient client = clientAssuming("0.9.0");

        // When
        GenerateResponse response = resultOf(client.generate(aThinkingRequest()));

        // Then
        assertThat(response.thinking()).isPresent();
    }

    @Test
    void refusesFeaturesForStreamingRequestsToo() {
        // Given
        OllamaClient client = clientAssuming("0.6.0");

        // When
        CompletableFuture<GenerateResponse> future = client.generateStreaming(aThinkingRequest(), chunk -> {
        });

        // Then
        assertThat(failureOf(future)).isInstanceOf(UnsupportedFeatureException.class);
        ollama.verify(0, postRequestedFor(urlEqualTo("/api/generate")));
    }

    @Test
    void detectsTheServerVersionOnceAndUsesItToCheckRequests() {
        // Given
        versionReturns(ollama, "0.8.0");
        OllamaClient client = clientDetectingTheVersion();

        // When
        CompletableFuture<GenerateResponse> first = client.generate(aThinkingRequest());
        CompletableFuture<GenerateResponse> second = client.generate(aThinkingRequest());

        // Then
        assertThat(failureOf(first)).isInstanceOf(UnsupportedFeatureException.class);
        assertThat(failureOf(second)).isInstanceOf(UnsupportedFeatureException.class);
        ollama.verify(1, getRequestedFor(urlEqualTo("/api/version")));
        ollama.verify(0, postRequestedFor(urlEqualTo("/api/generate")));
    }

    @Test
    void sendsRequestsWhenTheDetectedServerVersionSupportsThem() {
        // Given
        versionReturns(ollama, "0.13.0");
        generateReturns(ollama, "generate/v0.9.0/thinking-response.json");
        OllamaClient client = clientDetectingTheVersion();

        // When
        GenerateResponse response = resultOf(client.generate(aThinkingRequest()));

        // Then
        assertThat(response.thinking()).isPresent();
    }

    @Test
    void treatsDevelopmentBuildsAsTheLatestVersion() {
        // Given Ollama built from source, which reports 0.0.0
        versionReturns(ollama, "0.0.0");
        generateReturns(ollama, "generate/v0.9.0/thinking-response.json");
        OllamaClient client = clientDetectingTheVersion();

        // When
        GenerateResponse response = resultOf(client.generate(aThinkingRequest()));

        // Then
        assertThat(response.thinking()).isPresent();
    }

    @Test
    void triesToDetectTheVersionAgainAfterAFailure() {
        // Given the version endpoint fails at first
        ollama.stubFor(get(urlEqualTo("/api/version")).willReturn(aResponse().withStatus(503)));
        generateReturns(ollama, "generate/latest/response.json");
        OllamaClient client = clientDetectingTheVersion();
        Throwable firstFailure = failureOf(client.generate(aThinkingRequest()));

        // When it recovers
        versionReturns(ollama, "0.13.0");
        GenerateResponse response = resultOf(client.generate(aThinkingRequest()));

        // Then
        assertThat(firstFailure).isInstanceOf(OllamaApiException.class).hasMessageContaining("/api/version");
        assertThat(response.response()).isNotBlank();
        ollama.verify(2, getRequestedFor(urlEqualTo("/api/version")));
    }

    private static OllamaClient clientAssuming(String version) {
        return OllamaClient.builder()
                .withHost("localhost")
                .withPort(ollama.getPort())
                .withServerVersion(ServerVersion.assume(OllamaVersion.parse(version)))
                .build();
    }

    private static OllamaClient clientDetectingTheVersion() {
        return OllamaClient.builder()
                .withHost("localhost")
                .withPort(ollama.getPort())
                .withServerVersion(ServerVersion.detect())
                .build();
    }

    private static GenerateRequest aThinkingRequest() {
        return GenerateRequest.builder(ModelName.of("deepseek-r1:8b"), Prompt.of("Why is the sky blue?"))
                .withThinking(Thinking.ENABLED)
                .build();
    }
}
