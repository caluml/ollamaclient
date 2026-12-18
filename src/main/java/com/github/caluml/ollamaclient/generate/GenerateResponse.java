package com.github.caluml.ollamaclient.generate;

import com.github.caluml.ollamaclient.ModelName;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * A complete response from {@code POST /api/generate}.
 *
 * @param model      the model that generated the response
 * @param createdAt  when Ollama created the (final part of the) response
 * @param response   the generated text
 * @param thinking   what a thinking model thought before answering, if it did
 * @param doneReason why generation stopped; older versions of Ollama (before 0.1.3x) don't say
 * @param context    the deprecated token context, for passing to a later request; empty if Ollama didn't send it
 * @param statistics timings and token counts
 * @param rawJson    the response exactly as Ollama sent it (for streams, the final message), for anything newer
 *                   versions of Ollama send that this library doesn't know about
 */
public record GenerateResponse(ModelName model,
                               Instant createdAt,
                               String response,
                               Optional<String> thinking,
                               Optional<DoneReason> doneReason,
                               List<Integer> context,
                               GenerateStatistics statistics,
                               String rawJson) {

    public GenerateResponse {
        Objects.requireNonNull(model, "model must not be null");
        Objects.requireNonNull(createdAt, "createdAt must not be null");
        Objects.requireNonNull(response, "response must not be null");
        Objects.requireNonNull(thinking, "thinking must not be null");
        Objects.requireNonNull(doneReason, "doneReason must not be null");
        context = List.copyOf(Objects.requireNonNull(context, "context must not be null"));
        Objects.requireNonNull(statistics, "statistics must not be null");
        Objects.requireNonNull(rawJson, "rawJson must not be null");
    }
}
