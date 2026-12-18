package com.github.caluml.ollamaclient.generate;

import com.github.caluml.ollamaclient.ModelName;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/**
 * One piece of a streamed response, as Ollama sends it.
 *
 * @param model     the model generating the response
 * @param createdAt when Ollama created this chunk
 * @param response  the next piece of generated text; may be empty, e.g. while the model is thinking
 * @param thinking  the next piece of the model's thinking, if this chunk has some
 */
public record GenerateChunk(ModelName model,
                            Instant createdAt,
                            String response,
                            Optional<String> thinking) {

    public GenerateChunk {
        Objects.requireNonNull(model, "model must not be null");
        Objects.requireNonNull(createdAt, "createdAt must not be null");
        Objects.requireNonNull(response, "response must not be null");
        Objects.requireNonNull(thinking, "thinking must not be null");
    }
}
