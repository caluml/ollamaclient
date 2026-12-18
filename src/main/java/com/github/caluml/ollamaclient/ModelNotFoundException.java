package com.github.caluml.ollamaclient;

/**
 * The requested model isn't available on the server: it may need pulling first ({@code ollama pull <model>}).
 */
public class ModelNotFoundException extends OllamaApiException {

    public ModelNotFoundException(String endpoint,
                                  String errorMessage) {
        super(endpoint, 404, errorMessage);
    }
}
