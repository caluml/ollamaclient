package com.github.caluml.ollamaclient.internal.generate;

import com.github.caluml.ollamaclient.generate.GenerateChunk;
import com.github.caluml.ollamaclient.generate.GenerateResponse;
import com.github.caluml.ollamaclient.internal.json.JsonObject;

import java.util.Optional;

/**
 * Joins the chunks of a streamed response back together.
 */
public final class StreamedResponse {

    private final StringBuilder response = new StringBuilder();
    private final StringBuilder thinking = new StringBuilder();
    private boolean thought = false;

    public void add(GenerateChunk chunk) {
        response.append(chunk.response());
        chunk.thinking().ifPresent(text -> {
            thinking.append(text);
            thought = true;
        });
    }

    public GenerateResponse complete(JsonObject finalMessage,
                                     String rawJson) {
        return GenerateResponseJson.finalResponse(
                finalMessage,
                rawJson,
                response.toString(),
                thought ? Optional.of(thinking.toString()) : Optional.empty());
    }
}
