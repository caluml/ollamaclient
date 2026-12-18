package com.github.caluml.ollamaclient.internal.generate;

import com.github.caluml.ollamaclient.ModelName;
import com.github.caluml.ollamaclient.generate.DoneReason;
import com.github.caluml.ollamaclient.generate.GenerateChunk;
import com.github.caluml.ollamaclient.generate.GenerateResponse;
import com.github.caluml.ollamaclient.generate.GenerateStatistics;
import com.github.caluml.ollamaclient.internal.json.JsonArray;
import com.github.caluml.ollamaclient.internal.json.JsonException;
import com.github.caluml.ollamaclient.internal.json.JsonNumber;
import com.github.caluml.ollamaclient.internal.json.JsonObject;
import com.github.caluml.ollamaclient.internal.json.JsonValue;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Optional;

/**
 * Reads the JSON messages of {@code POST /api/generate}. Every version of Ollama sends {@code model} and
 * {@code created_at}; everything else is treated as optional, and unknown fields are ignored, so responses from
 * both older and newer versions can be read.
 *
 * @throws JsonException from every method, if a message doesn't have the expected shape
 */
public final class GenerateResponseJson {

    private static final Logger log = LoggerFactory.getLogger(GenerateResponseJson.class);

    private GenerateResponseJson() {
    }

    public static boolean isDone(JsonObject message) {
        return message.optionalBoolean("done").orElse(false);
    }

    public static GenerateChunk chunk(JsonObject message) {
        return new GenerateChunk(
                model(message),
                createdAt(message),
                message.optionalString("response").orElse(""),
                thinking(message));
    }

    /**
     * A response that arrived in one message.
     */
    public static GenerateResponse response(JsonObject message,
                                            String rawJson) {
        return finalResponse(
                message,
                rawJson,
                message.optionalString("response").orElse(""),
                thinking(message));
    }

    /**
     * A response that was streamed: the text was spread across all the messages, and the final message has the
     * statistics.
     */
    public static GenerateResponse finalResponse(JsonObject finalMessage,
                                                 String rawJson,
                                                 String response,
                                                 Optional<String> thinking) {
        return new GenerateResponse(
                model(finalMessage),
                createdAt(finalMessage),
                response,
                thinking,
                finalMessage.optionalString("done_reason").map(GenerateResponseJson::doneReason),
                context(finalMessage),
                statistics(finalMessage),
                rawJson);
    }

    private static ModelName model(JsonObject message) {
        String model = message.requiredString("model");
        try {
            return ModelName.of(model);
        } catch (IllegalArgumentException e) {
            throw new JsonException("\"model\" is not a valid model name: " + e.getMessage());
        }
    }

    private static Instant createdAt(JsonObject message) {
        String createdAt = message.requiredString("created_at");
        try {
            return OffsetDateTime.parse(createdAt).toInstant();
        } catch (DateTimeParseException e) {
            throw new JsonException("\"created_at\" is not an RFC 3339 timestamp: " + createdAt);
        }
    }

    private static Optional<String> thinking(JsonObject message) {
        return message.optionalString("thinking").filter(thinking -> !thinking.isEmpty());
    }

    private static DoneReason doneReason(String reason) {
        return switch (reason) {
            case "stop" -> DoneReason.STOP;
            case "length" -> DoneReason.LENGTH;
            case "load" -> DoneReason.LOAD;
            case "unload" -> DoneReason.UNLOAD;
            default -> {
                log.debug("Ollama gave a done_reason this library doesn't know: {}", reason);
                yield DoneReason.UNKNOWN;
            }
        };
    }

    private static List<Integer> context(JsonObject message) {
        return message.optionalArray("context")
                .map(JsonArray::elements)
                .orElse(List.of())
                .stream()
                .map(GenerateResponseJson::token)
                .toList();
    }

    private static Integer token(JsonValue value) {
        if (value instanceof JsonNumber number) {
            try {
                return number.value().intValueExact();
            } catch (ArithmeticException e) {
                throw new JsonException("\"context\" should only contain whole numbers, but contained " + number.value());
            }
        }
        throw new JsonException("\"context\" should only contain numbers");
    }

    private static GenerateStatistics statistics(JsonObject message) {
        return new GenerateStatistics(
                nanoseconds(message, "total_duration"),
                nanoseconds(message, "load_duration"),
                message.optionalInt("prompt_eval_count"),
                nanoseconds(message, "prompt_eval_duration"),
                message.optionalInt("eval_count"),
                nanoseconds(message, "eval_duration"));
    }

    private static Optional<Duration> nanoseconds(JsonObject message,
                                                  String name) {
        return message.optionalLong(name).map(Duration::ofNanos);
    }
}
