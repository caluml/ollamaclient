package com.github.caluml.ollamaclient;

import com.github.caluml.ollamaclient.generate.GenerateChunk;
import com.github.caluml.ollamaclient.generate.GenerateRequest;
import com.github.caluml.ollamaclient.generate.GenerateResponse;

import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

/**
 * A client for one Ollama server. Create it once and share it: it is thread-safe and reuses connections.
 * <p>
 * Every call returns a future. When a call fails, the future fails with an {@link OllamaException}
 * (so {@code join()} throws a {@code CompletionException} whose cause is the {@code OllamaException}).
 */
public interface OllamaClient {

    /**
     * A client for Ollama on localhost:11434 over plain HTTP, with the default timeouts.
     */
    static OllamaClient create() {
        return builder().build();
    }

    /**
     * A builder to configure where Ollama is and how to talk to it.
     */
    static OllamaClientBuilder builder() {
        return new OllamaClientBuilder();
    }

    /**
     * Generates a completion for a prompt, waiting until it is complete ({@code POST /api/generate}, not streamed).
     *
     * @return the whole response, once the model has finished
     */
    CompletableFuture<GenerateResponse> generate(GenerateRequest request);

    /**
     * Generates a completion for a prompt, passing each piece of text to {@code chunkConsumer} as soon as Ollama
     * sends it ({@code POST /api/generate}, streamed).
     * <p>
     * {@code chunkConsumer} is called on an HTTP client thread, one chunk at a time, in order. If it throws, the
     * stream is abandoned and the returned future fails with what it threw.
     *
     * @return the whole response (all the text joined together, plus the final statistics), once the model has
     * finished
     */
    CompletableFuture<GenerateResponse> generateStreaming(GenerateRequest request,
                                                          Consumer<GenerateChunk> chunkConsumer);

    /**
     * Asks the server which version of Ollama it is running ({@code GET /api/version}).
     */
    CompletableFuture<OllamaVersion> version();
}
