package com.github.caluml.ollamaclient.internal.json;

import java.util.Objects;

/**
 * Reads and writes JSON text. Internal: not part of the library's API.
 * <p>
 * Ollama's API only needs plain JSON objects, so this small implementation keeps the library free of a JSON
 * library dependency (and the version conflicts that come with one).
 */
public final class Json {

    private Json() {
    }

    /**
     * @throws JsonException if the text isn't valid JSON
     */
    public static JsonValue parse(String text) {
        Objects.requireNonNull(text, "text must not be null");
        return new JsonParser(text).parseDocument();
    }

    public static String write(JsonValue value) {
        Objects.requireNonNull(value, "value must not be null");
        return new JsonWriter().write(value);
    }
}
