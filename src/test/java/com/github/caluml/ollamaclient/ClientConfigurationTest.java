package com.github.caluml.ollamaclient;

import com.github.caluml.ollamaclient.generate.GenerateRequest;
import com.github.caluml.ollamaclient.generate.GenerateResponse;
import com.github.caluml.ollamaclient.generate.Prompt;
import com.github.caluml.ollamaclient.support.TrustAllCertificates;
import com.github.tomakehurst.wiremock.http.Fault;
import com.github.tomakehurst.wiremock.junit5.WireMockExtension;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

import java.io.IOException;
import java.net.ServerSocket;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;

import static com.github.caluml.ollamaclient.support.Futures.failureOf;
import static com.github.caluml.ollamaclient.support.Futures.resultOf;
import static com.github.caluml.ollamaclient.support.OllamaStubs.clientFor;
import static com.github.caluml.ollamaclient.support.OllamaStubs.generateReturns;
import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.matching;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ClientConfigurationTest {

    @RegisterExtension
    static WireMockExtension ollama = WireMockExtension.newInstance()
            .options(wireMockConfig().dynamicPort())
            .build();

    @RegisterExtension
    static WireMockExtension ollamaOverHttps = WireMockExtension.newInstance()
            .options(wireMockConfig().httpDisabled(true).dynamicHttpsPort())
            .build();

    @Test
    void connectsToTheConfiguredHostAndPort() {
        // Given
        generateReturns(ollama, "generate/latest/response.json");
        OllamaClient client = OllamaClient.builder()
                .withHost("127.0.0.1")
                .withPort(ollama.getPort())
                .build();

        // When
        GenerateResponse response = resultOf(client.generate(aRequest()));

        // Then
        assertThat(response.response()).isNotBlank();
    }

    @Test
    void identifiesItselfWithAUserAgent() {
        // Given
        generateReturns(ollama, "generate/latest/response.json");

        // When
        resultOf(clientFor(ollama).generate(aRequest()));

        // Then
        ollama.verify(postRequestedFor(urlEqualTo("/api/generate"))
                .withHeader("User-Agent", matching("ollamaclient-java.*")));
    }

    @Test
    void connectsOverHttpsWhenSslIsEnabled() {
        // Given
        generateReturns(ollamaOverHttps, "generate/latest/response.json");
        OllamaClient client = OllamaClient.builder()
                .withHost("localhost")
                .withPort(ollamaOverHttps.getHttpsPort())
                .withSsl(true)
                .withSslContext(TrustAllCertificates.sslContext())
                .build();

        // When
        GenerateResponse response = resultOf(client.generate(aRequest()));

        // Then
        assertThat(response.response()).isNotBlank();
    }

    @Test
    void failsWithAConnectionErrorNamingTheServerWhenNothingIsListening() throws IOException {
        // Given
        int unusedPort = anUnusedPort();
        OllamaClient client = OllamaClient.builder()
                .withHost("localhost")
                .withPort(unusedPort)
                .build();

        // When
        CompletableFuture<GenerateResponse> future = client.generate(aRequest());

        // Then
        assertThat(failureOf(future))
                .isInstanceOf(OllamaConnectionException.class)
                .hasMessageContaining("http://localhost:" + unusedPort);
    }

    @Test
    void failsWithAConnectionErrorWhenTheConnectionIsReset() {
        // Given
        ollama.stubFor(post(urlEqualTo("/api/generate"))
                .willReturn(aResponse().withFault(Fault.CONNECTION_RESET_BY_PEER)));

        // When
        CompletableFuture<GenerateResponse> future = clientFor(ollama).generate(aRequest());

        // Then
        assertThat(failureOf(future)).isInstanceOf(OllamaConnectionException.class);
    }

    @Test
    void failsWithATimeoutWhenOllamaTakesTooLongToRespond() {
        // Given
        ollama.stubFor(post(urlEqualTo("/api/generate"))
                .willReturn(aResponse().withStatus(200).withFixedDelay(2_000).withBody("{}")));
        OllamaClient client = OllamaClient.builder()
                .withHost("localhost")
                .withPort(ollama.getPort())
                .withResponseTimeout(Duration.ofMillis(200))
                .build();

        // When
        CompletableFuture<GenerateResponse> future = client.generate(aRequest());

        // Then
        assertThat(failureOf(future))
                .isInstanceOf(OllamaTimeoutException.class)
                .hasMessageContaining("PT0.2S");
    }

    @Test
    void rejectsAHostThatIncludesAScheme() {
        // Given
        OllamaClientBuilder builder = OllamaClient.builder();

        // When / Then
        assertThatThrownBy(() -> builder.withHost("https://ollama.example.com"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("withSsl");
    }

    @Test
    void rejectsAHostThatIncludesAPort() {
        // Given
        OllamaClientBuilder builder = OllamaClient.builder();

        // When / Then
        assertThatThrownBy(() -> builder.withHost("ollama.example.com:11434"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("withPort");
    }

    @Test
    void rejectsABlankHost() {
        // Given
        OllamaClientBuilder builder = OllamaClient.builder();

        // When / Then
        assertThatThrownBy(() -> builder.withHost(" "))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void rejectsPortsOutsideTheValidRange() {
        // Given
        OllamaClientBuilder builder = OllamaClient.builder();

        // When / Then
        assertThatThrownBy(() -> builder.withPort(0)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> builder.withPort(65_536)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void rejectsTimeoutsThatAreNotPositive() {
        // Given
        OllamaClientBuilder builder = OllamaClient.builder();

        // When / Then
        assertThatThrownBy(() -> builder.withConnectTimeout(Duration.ZERO)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> builder.withResponseTimeout(Duration.ofSeconds(-1))).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void rejectsAnSslContextWhenSslIsNotEnabled() {
        // Given
        OllamaClientBuilder builder = OllamaClient.builder()
                .withSslContext(TrustAllCertificates.sslContext());

        // When / Then
        assertThatThrownBy(builder::build)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("withSsl(true)");
    }

    private static GenerateRequest aRequest() {
        return GenerateRequest.builder(ModelName.of("llama3.2"), Prompt.of("Why is the sky blue?")).build();
    }

    private static int anUnusedPort() throws IOException {
        try (ServerSocket socket = new ServerSocket(0)) {
            return socket.getLocalPort();
        }
    }
}
