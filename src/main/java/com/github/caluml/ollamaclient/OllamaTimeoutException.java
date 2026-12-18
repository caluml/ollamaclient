package com.github.caluml.ollamaclient;

/**
 * Ollama did not accept the connection, or did not respond, within the configured timeout.
 */
public class OllamaTimeoutException extends OllamaException {

    public OllamaTimeoutException(String message,
                                  Throwable cause) {
        super(message, cause);
    }
}
