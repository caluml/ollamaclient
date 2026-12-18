package com.github.caluml.ollamaclient.support;

import com.github.caluml.ollamaclient.OllamaClient;
import com.github.tomakehurst.wiremock.junit5.WireMockExtension;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;

/**
 * Stubs that mimic what a real Ollama server sends back.
 */
public final class OllamaStubs {

    private OllamaStubs() {
    }

    public static OllamaClient clientFor(WireMockExtension wireMock) {
        return OllamaClient.builder()
                .withHost("localhost")
                .withPort(wireMock.getPort())
                .build();
    }

    public static void generateReturns(WireMockExtension wireMock,
                                       String fixture) {
        wireMock.stubFor(post(urlEqualTo("/api/generate"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json; charset=utf-8")
                        .withBody(Fixtures.read(fixture))));
    }

    public static void generateStreams(WireMockExtension wireMock,
                                       String fixture) {
        wireMock.stubFor(post(urlEqualTo("/api/generate"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/x-ndjson")
                        .withBody(Fixtures.read(fixture))));
    }

    public static void generateFails(WireMockExtension wireMock,
                                     int status,
                                     String body) {
        wireMock.stubFor(post(urlEqualTo("/api/generate"))
                .willReturn(aResponse()
                        .withStatus(status)
                        .withHeader("Content-Type", "application/json; charset=utf-8")
                        .withBody(body)));
    }

    public static void versionReturns(WireMockExtension wireMock,
                                      String version) {
        wireMock.stubFor(get(urlEqualTo("/api/version"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json; charset=utf-8")
                        .withBody("""
                                {"version":"%s"}""".formatted(version))));
    }
}
