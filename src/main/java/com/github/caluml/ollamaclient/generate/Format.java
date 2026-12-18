package com.github.caluml.ollamaclient.generate;

import com.github.caluml.ollamaclient.internal.json.Json;
import com.github.caluml.ollamaclient.internal.json.JsonException;
import com.github.caluml.ollamaclient.internal.json.JsonObject;
import com.github.caluml.ollamaclient.internal.json.JsonValue;

import java.util.Objects;

/**
 * Constrains the model to respond with JSON.
 */
public sealed interface Format {

    /**
     * Any valid JSON. Tell the model in the prompt what JSON you want, too.
     */
    static Format json() {
        return new AnyJson();
    }

    /**
     * JSON matching a JSON schema ("structured outputs"). Requires Ollama 0.5.0 or newer.
     *
     * @param jsonSchema the schema, as JSON text
     * @throws IllegalArgumentException if the schema isn't a JSON object
     */
    static Format schema(String jsonSchema) {
        return new Schema(jsonSchema);
    }

    record AnyJson() implements Format {
    }

    record Schema(String jsonSchema) implements Format {

        public Schema {
            Objects.requireNonNull(jsonSchema, "jsonSchema must not be null");
            JsonValue parsed;
            try {
                parsed = Json.parse(jsonSchema);
            } catch (JsonException e) {
                throw new IllegalArgumentException("jsonSchema is not valid JSON: " + e.getMessage(), e);
            }
            if (!(parsed instanceof JsonObject)) {
                throw new IllegalArgumentException("jsonSchema must be a JSON object, but was: " + jsonSchema);
            }
        }
    }
}
