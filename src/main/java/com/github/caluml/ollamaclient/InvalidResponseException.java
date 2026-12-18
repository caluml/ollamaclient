package com.github.caluml.ollamaclient;

/**
 * Ollama responded, but not with something this library understands.
 */
public class InvalidResponseException extends OllamaException {

    public InvalidResponseException(String message) {
        super(message);
    }

    public InvalidResponseException(String message,
                                    Throwable cause) {
        super(message, cause);
    }
}
