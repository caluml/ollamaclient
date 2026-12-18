package com.github.caluml.ollamaclient;

/**
 * The base of every failure reported by this library.
 */
public class OllamaException extends RuntimeException {

    public OllamaException(String message) {
        super(message);
    }

    public OllamaException(String message,
                           Throwable cause) {
        super(message, cause);
    }
}
