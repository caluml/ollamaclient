package com.github.caluml.ollamaclient;

/**
 * Ollama received the request but reported an error, either with an HTTP error status or part way through a
 * streamed response.
 */
public class OllamaApiException extends OllamaException {

    private final int httpStatus;
    private final String errorMessage;

    public OllamaApiException(String endpoint,
                              int httpStatus,
                              String errorMessage) {
        super("Ollama returned HTTP " + httpStatus + " from " + endpoint + ": " + errorMessage);
        this.httpStatus = httpStatus;
        this.errorMessage = errorMessage;
    }

    /**
     * The HTTP status of the response. An error reported part way through a stream has the status of the
     * stream, normally 200.
     */
    public int httpStatus() {
        return httpStatus;
    }

    /**
     * The error as Ollama described it, e.g. {@code model "llama9" not found, try pulling it first}.
     */
    public String errorMessage() {
        return errorMessage;
    }
}
