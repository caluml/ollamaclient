package com.github.caluml.ollamaclient.internal.generate;

import com.github.caluml.ollamaclient.generate.Format;
import com.github.caluml.ollamaclient.generate.GenerateRequest;
import com.github.caluml.ollamaclient.generate.Image;
import com.github.caluml.ollamaclient.generate.KeepAlive;
import com.github.caluml.ollamaclient.generate.ModelOptions;
import com.github.caluml.ollamaclient.generate.Thinking;
import com.github.caluml.ollamaclient.internal.json.Json;
import com.github.caluml.ollamaclient.internal.json.JsonArray;
import com.github.caluml.ollamaclient.internal.json.JsonBoolean;
import com.github.caluml.ollamaclient.internal.json.JsonNumber;
import com.github.caluml.ollamaclient.internal.json.JsonObject;
import com.github.caluml.ollamaclient.internal.json.JsonString;
import com.github.caluml.ollamaclient.internal.json.JsonValue;

import java.math.BigDecimal;
import java.util.List;

/**
 * Writes a {@link GenerateRequest} as the JSON body of {@code POST /api/generate}. Optional values that weren't
 * set are left out, so Ollama (or the model) applies its own defaults.
 */
public final class GenerateRequestJson {

    private GenerateRequestJson() {
    }

    public static String write(GenerateRequest request,
                               boolean stream) {
        JsonObject.Builder json = JsonObject.builder()
                .put("model", request.model().value())
                .put("prompt", request.prompt().text())
                .put("stream", stream);
        if (!request.images().isEmpty()) {
            json.put("images", images(request.images()));
        }
        request.systemPrompt().ifPresent(systemPrompt -> json.put("system", systemPrompt));
        request.suffix().ifPresent(suffix -> json.put("suffix", suffix));
        request.thinking().ifPresent(thinking -> json.put("think", thinking(thinking)));
        request.format().ifPresent(format -> json.put("format", format(format)));
        if (request.raw()) {
            json.put("raw", true);
        }
        request.keepAlive().ifPresent(keepAlive -> json.put("keep_alive", keepAlive(keepAlive)));
        request.options().ifPresent(options -> json.put("options", options(options)));
        return Json.write(json.build());
    }

    private static JsonArray images(List<Image> images) {
        List<JsonValue> encoded = images.stream()
                .map(image -> (JsonValue) new JsonString(image.base64()))
                .toList();
        return new JsonArray(encoded);
    }

    private static JsonValue thinking(Thinking thinking) {
        return switch (thinking) {
            case ENABLED -> JsonBoolean.TRUE;
            case DISABLED -> JsonBoolean.FALSE;
            case LOW -> new JsonString("low");
            case MEDIUM -> new JsonString("medium");
            case HIGH -> new JsonString("high");
        };
    }

    private static JsonValue format(Format format) {
        return switch (format) {
            case Format.AnyJson ignored -> new JsonString("json");
            case Format.Schema schema -> Json.parse(schema.jsonSchema());
        };
    }

    /**
     * Ollama reads a number as seconds (negative meaning forever) and a string as a Go duration such as "1500ms".
     */
    private static JsonValue keepAlive(KeepAlive keepAlive) {
        if (keepAlive.isForever()) {
            return new JsonNumber(BigDecimal.valueOf(-1));
        }
        if (keepAlive.duration().isZero()) {
            return new JsonNumber(BigDecimal.ZERO);
        }
        return new JsonString(keepAlive.duration().toMillis() + "ms");
    }

    private static JsonObject options(ModelOptions options) {
        JsonObject.Builder json = JsonObject.builder();
        options.temperature().ifPresent(value -> json.put("temperature", value));
        options.seed().ifPresent(value -> json.put("seed", value));
        options.topK().ifPresent(value -> json.put("top_k", value));
        options.topP().ifPresent(value -> json.put("top_p", value));
        options.minP().ifPresent(value -> json.put("min_p", value));
        options.contextLength().ifPresent(value -> json.put("num_ctx", value));
        options.maxTokens().ifPresent(value -> json.put("num_predict", value));
        options.repeatPenalty().ifPresent(value -> json.put("repeat_penalty", value));
        options.repeatLastN().ifPresent(value -> json.put("repeat_last_n", value));
        options.presencePenalty().ifPresent(value -> json.put("presence_penalty", value));
        options.frequencyPenalty().ifPresent(value -> json.put("frequency_penalty", value));
        if (!options.stopSequences().isEmpty()) {
            List<JsonValue> stops = options.stopSequences().stream()
                    .map(stop -> (JsonValue) new JsonString(stop))
                    .toList();
            json.put("stop", new JsonArray(stops));
        }
        return json.build();
    }
}
