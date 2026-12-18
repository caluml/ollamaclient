package com.github.caluml.ollamaclient;

/**
 * Ollama could not be reached, or the connection failed part way through.
 */
public class OllamaConnectionException extends OllamaException {

    public OllamaConnectionException(String message,
                                     Throwable cause) {
        super(message, cause);
    }
}
